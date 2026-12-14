#!/usr/bin/env node
// Dependency-free PNG helper for the Visual Inspector (the Paperclip image has node, but no ImageMagick/PIL).
//
//   node png.mjs info  <in.png>                                     -> "<width> <height>"
//   node png.mjs tiles <in.png> <outDir> [cols] [rows]              -> native-resolution tiles (default 2x3, 8% overlap)
//   node png.mjs crop  <in.png> <out.png> <x> <y> <w> <h> [--scale S] [--pad P] [--mark]
//        x/y/w/h in image pixels, or in CSS pixels with --scale <devicePixelRatio>.
//        --pad adds context around the box (image px, default 60), --mark draws a red frame around x/y/w/h.
//
// Read tools downscale big screenshots; tiles/crops keep the original pixels so small overlaps stay visible.
import fs from 'node:fs'
import path from 'node:path'
import zlib from 'node:zlib'

const SIG = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a])

function decode(file) {
  const buf = fs.readFileSync(file)
  if (!buf.subarray(0, 8).equals(SIG)) throw new Error(`${file}: not a PNG`)
  let pos = 8
  let width, height, bitDepth, colorType, interlace
  const idat = []
  while (pos < buf.length) {
    const len = buf.readUInt32BE(pos)
    const type = buf.toString('ascii', pos + 4, pos + 8)
    const data = buf.subarray(pos + 8, pos + 8 + len)
    if (type === 'IHDR') {
      width = data.readUInt32BE(0)
      height = data.readUInt32BE(4)
      bitDepth = data[8]
      colorType = data[9]
      interlace = data[12]
    } else if (type === 'IDAT') idat.push(data)
    else if (type === 'IEND') break
    pos += 12 + len
  }
  const channels = { 0: 1, 2: 3, 4: 2, 6: 4 }[colorType]
  if (bitDepth !== 8 || !channels || interlace) throw new Error(`${file}: unsupported PNG (depth ${bitDepth}, type ${colorType}, interlace ${interlace})`)
  const raw = zlib.inflateSync(Buffer.concat(idat))
  const bpp = channels
  const stride = width * bpp
  const px = Buffer.alloc(width * height * 4)
  let prev = Buffer.alloc(stride)
  for (let y = 0; y < height; y++) {
    const f = raw[y * (stride + 1)]
    const line = Buffer.from(raw.subarray(y * (stride + 1) + 1, (y + 1) * (stride + 1)))
    for (let i = 0; i < stride; i++) {
      const a = i >= bpp ? line[i - bpp] : 0
      const b = prev[i]
      const c = i >= bpp ? prev[i - bpp] : 0
      let v
      switch (f) {
        case 0: v = 0; break
        case 1: v = a; break
        case 2: v = b; break
        case 3: v = (a + b) >> 1; break
        case 4: {
          const p = a + b - c
          const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c)
          v = pa <= pb && pa <= pc ? a : pb <= pc ? b : c
          break
        }
        default: throw new Error(`bad filter ${f}`)
      }
      line[i] = (line[i] + v) & 0xff
    }
    for (let x = 0; x < width; x++) {
      const s = x * bpp, d = (y * width + x) * 4
      if (channels >= 3) { px[d] = line[s]; px[d + 1] = line[s + 1]; px[d + 2] = line[s + 2] }
      else { px[d] = px[d + 1] = px[d + 2] = line[s] }
      px[d + 3] = channels === 4 ? line[s + 3] : channels === 2 ? line[s + 1] : 255
    }
    prev = line
  }
  return { width, height, px }
}

function crc32(b) {
  let c, crc = 0xffffffff
  for (let n = 0; n < b.length; n++) {
    c = (crc ^ b[n]) & 0xff
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
    crc = (crc >>> 8) ^ c
  }
  return (crc ^ 0xffffffff) >>> 0
}

function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length)
  const td = Buffer.concat([Buffer.from(type, 'ascii'), data])
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td))
  return Buffer.concat([len, td, crc])
}

function encode(file, { width, height, px }) {
  const ihdr = Buffer.alloc(13)
  ihdr.writeUInt32BE(width, 0); ihdr.writeUInt32BE(height, 4)
  ihdr[8] = 8; ihdr[9] = 6
  const raw = Buffer.alloc((width * 4 + 1) * height)
  for (let y = 0; y < height; y++) px.copy(raw, y * (width * 4 + 1) + 1, y * width * 4, (y + 1) * width * 4)
  fs.mkdirSync(path.dirname(file), { recursive: true })
  fs.writeFileSync(file, Buffer.concat([SIG, chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]))
}

function sub(img, x, y, w, h) {
  x = Math.max(0, Math.round(x)); y = Math.max(0, Math.round(y))
  w = Math.min(img.width - x, Math.round(w)); h = Math.min(img.height - y, Math.round(h))
  if (w <= 0 || h <= 0) throw new Error(`region outside the image (${img.width}x${img.height})`)
  const px = Buffer.alloc(w * h * 4)
  for (let r = 0; r < h; r++) img.px.copy(px, r * w * 4, ((y + r) * img.width + x) * 4, ((y + r) * img.width + x + w) * 4)
  return { width: w, height: h, px, x, y }
}

function frame(img, x, y, w, h, t) {
  const set = (px, py) => {
    if (px < 0 || py < 0 || px >= img.width || py >= img.height) return
    const d = (py * img.width + px) * 4
    img.px[d] = 230; img.px[d + 1] = 0; img.px[d + 2] = 0; img.px[d + 3] = 255
  }
  for (let i = 0; i < t; i++) {
    for (let px = x - i; px <= x + w + i; px++) { set(px, y - i); set(px, y + h + i) }
    for (let py = y - i; py <= y + h + i; py++) { set(x - i, py); set(x + w + i, py) }
  }
}

const [cmd, ...args] = process.argv.slice(2)
const flag = (name, def) => {
  const i = args.indexOf(name)
  if (i < 0) return def
  const v = args[i + 1]
  args.splice(i, v === undefined || v.startsWith('--') ? 1 : 2)
  return v === undefined || v.startsWith('--') ? true : Number(v)
}

if (cmd === 'info') {
  const img = decode(args[0])
  console.log(`${img.width} ${img.height}`)
} else if (cmd === 'tiles') {
  const [file, outDir, cols = 2, rows = 3] = args
  const img = decode(file)
  const c = Number(cols), r = Number(rows)
  const tw = Math.ceil(img.width / c), th = Math.ceil(img.height / r)
  const ox = Math.round(tw * 0.08), oy = Math.round(th * 0.08)
  const base = path.basename(file, '.png')
  for (let j = 0; j < r; j++) {
    for (let i = 0; i < c; i++) {
      const t = sub(img, i * tw - (i ? ox : 0), j * th - (j ? oy : 0), tw + ox, th + oy)
      const out = path.join(outDir, `${base}__x${t.x}_y${t.y}.png`)
      encode(out, t)
      console.log(`${out}  (image px x=${t.x} y=${t.y} w=${t.width} h=${t.height})`)
    }
  }
} else if (cmd === 'crop') {
  const scale = flag('--scale', 1)
  const pad = flag('--pad', 60)
  const mark = flag('--mark', false)
  const [file, out, ...nums] = args
  const [x, y, w, h] = nums.map((n) => Number(n) * scale)
  if ([x, y, w, h].some((n) => !Number.isFinite(n))) throw new Error('crop needs x y w h')
  const img = decode(file)
  if (mark) frame(img, Math.round(x), Math.round(y), Math.round(w), Math.round(h), Math.max(3, Math.round(scale * 2)))
  const t = sub(img, x - pad, y - pad, w + 2 * pad, h + 2 * pad)
  encode(out, t)
  console.log(`${out}  (image px x=${t.x} y=${t.y} w=${t.width} h=${t.height})`)
} else {
  console.error('usage: png.mjs info <in> | tiles <in> <outDir> [cols] [rows] | crop <in> <out> x y w h [--scale S] [--pad P] [--mark]')
  process.exit(1)
}
