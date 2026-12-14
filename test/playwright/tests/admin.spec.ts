import { assertHealthy, test } from '../fixtures/test-fixture'
import { adminRoutes } from './routes'

for (const route of adminRoutes) {
  test(`admin ${route.name}`, async ({ inspect }) => {
    const record = await inspect(route)
    assertHealthy(record)
  })
}
