import { Reference } from '@open-event/core'

export function hasLink(message: string, reference: Reference): boolean {
  return message.split('\n').includes(toLine(reference))
}

export function toggleLink(message: string, reference: Reference): string {
  const line = toLine(reference)
  if (hasLink(message, reference)) {
    return message
      .split('\n')
      .filter((l) => l !== line)
      .join('\n')
      .trimEnd()
  }
  const text = message.trimEnd()
  if (!text) return line
  const isList = /: https:\/\/\S+$/.test(text.split('\n').at(-1) ?? '')
  return `${text}${isList ? '\n' : '\n\n'}${line}`
}

function toLine(reference: Reference): string {
  return `${reference.title}: ${reference.url}`
}
