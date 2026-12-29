import FileSaver from 'file-saver'

const FORMULA = /^[=+\-@\t\r]/
const PHONE_NUMBER = /^\+[\d\s()/-]+$/

export function toCsv(rows: string[][]): string {
  return rows.map((row) => row.map(toCell).join(';')).join('\r\n')
}

export function downloadCsv(rows: string[][], fileName: string) {
  FileSaver.saveAs(new Blob(['\uFEFF' + toCsv(rows)], { type: 'text/csv;charset=utf-8' }), fileName)
}

function toCell(value: string): string {
  const text = FORMULA.test(value) && !PHONE_NUMBER.test(value) ? `'${value}` : value
  return `"${text.replace(/"/g, '""')}"`
}
