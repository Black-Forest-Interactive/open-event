import { assertHealthy, test } from '../fixtures/test-fixture'
import { portalRoutes } from './routes'

for (const route of portalRoutes) {
  test(`portal ${route.name}`, async ({ inspect }) => {
    const record = await inspect(route)
    assertHealthy(record)
  })
}
