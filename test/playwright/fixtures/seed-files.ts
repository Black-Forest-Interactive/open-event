import path from 'node:path'
import { AUTH_DIR } from '../playwright.config'

/** Event ids per role for the detail screenshots, written by tests/auth.setup.ts, read by the fixture. */
export const IDS_FILE = path.join(AUTH_DIR, 'discovered-ids.json')
/** Session of the visitor user (or a copy of the organizer's session if no visitor user is configured). */
export const VISITOR_STATE = path.join(AUTH_DIR, 'portal-visitor.json')
