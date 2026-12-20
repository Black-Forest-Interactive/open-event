import { VISITOR_STATE } from '../fixtures/seed-files'
import { assertHealthy, test } from '../fixtures/test-fixture'
import { portalRoutes } from './routes'

for (const route of portalRoutes.filter((r) => r.as !== 'visitor')) {
  test(`portal ${route.name}`, async ({ inspect }) => {
    const record = await inspect(route)
    assertHealthy(record)
  })
}

test.describe('as visitor', () => {
  test.use({ storageState: VISITOR_STATE })
  for (const route of portalRoutes.filter((r) => r.as === 'visitor')) {
    test(`portal ${route.name}`, async ({ inspect }) => {
      const record = await inspect(route)
      assertHealthy(record)
    })
  }
})
