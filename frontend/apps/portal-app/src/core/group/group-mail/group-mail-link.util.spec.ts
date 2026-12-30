import { hasLink, toggleLink } from './group-mail-link.util'

const link = (id: number, title: string) => ({ id, title, url: `https://cloud.example.com/s/${id}`, section: '', description: '' })

describe('links in the mail', () => {
  it('collects links at the end', () => {
    const first = toggleLink('Hallo,\n', link(1, 'Noten'))
    expect(first).toBe('Hallo,\n\nNoten: https://cloud.example.com/s/1')
    expect(toggleLink(first, link(2, 'Plan'))).toBe(first + '\nPlan: https://cloud.example.com/s/2')
    expect(toggleLink('', link(1, 'Noten'))).toBe('Noten: https://cloud.example.com/s/1')
  })

  it('removes a link again', () => {
    const text = toggleLink(toggleLink('Hallo', link(1, 'Noten')), link(2, 'Plan'))
    expect(hasLink(text, link(1, 'Noten'))).toBe(true)
    expect(toggleLink(text, link(1, 'Noten'))).toBe('Hallo\n\nPlan: https://cloud.example.com/s/2')
    expect(toggleLink(toggleLink('Hallo', link(1, 'Noten')), link(1, 'Noten'))).toBe('Hallo')
  })
})
