export const MAIL_FILE_TYPES = ['pdf', 'txt', 'csv', 'jpg', 'jpeg', 'png', 'gif', 'webp', 'heic', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'odt', 'ods', 'odp']
export const MAX_MAIL_FILES = 5
export const MAX_MAIL_SIZE = 5 * 1024 * 1024

export type MailFileError = 'type' | 'empty' | 'amount' | 'size'

export function checkMailFiles(files: Pick<File, 'name' | 'size'>[]): MailFileError | undefined {
  if (files.some((f) => !MAIL_FILE_TYPES.includes(getExtension(f.name)))) return 'type'
  if (files.some((f) => f.size === 0)) return 'empty'
  if (files.length > MAX_MAIL_FILES) return 'amount'
  return files.reduce((sum, f) => sum + f.size, 0) > MAX_MAIL_SIZE ? 'size' : undefined
}

export function readAsBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(`${reader.result}`.split(',')[1] ?? '')
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(file)
  })
}

function getExtension(name: string): string {
  const index = name.lastIndexOf('.')
  return index > 0 ? name.slice(index + 1).toLowerCase() : ''
}
