import { checkMailFiles, MAX_MAIL_SIZE, readAsBase64 } from './group-mail-file.util'

const file = (name: string, size = 10) => ({ name, size })

describe('group mail files', () => {
  it('accepts known types within the limits', () => {
    expect(checkMailFiles([])).toBeUndefined()
    expect(checkMailFiles([file('Plan.PDF', MAX_MAIL_SIZE - 10), file('saal.jpg')])).toBeUndefined()
  })

  it('rejects everything else', () => {
    expect(checkMailFiles([file('run.exe')])).toBe('type')
    expect(checkMailFiles([file('.pdf')])).toBe('type')
    expect(checkMailFiles([file('a.pdf', 0)])).toBe('empty')
    expect(checkMailFiles(['1', '2', '3', '4', '5', '6'].map((n) => file(n + '.pdf')))).toBe('amount')
    expect(checkMailFiles([file('a.pdf', MAX_MAIL_SIZE), file('b.pdf', 1)])).toBe('size')
  })

  it('reads the content without the data url prefix', async () => {
    expect(await readAsBase64(new File(['abc'], 'a.txt'))).toBe('YWJj')
  })
})
