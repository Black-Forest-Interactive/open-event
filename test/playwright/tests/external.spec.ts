import { assertHealthy, test } from '../fixtures/test-fixture'
import { externalRoutes } from './routes'

for (const route of externalRoutes) {
  test(`external ${route.name}`, async ({ inspect }) => {
    const record = await inspect(route)
    assertHealthy(record)
  })
}
