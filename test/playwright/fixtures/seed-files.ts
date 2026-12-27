import path from 'node:path'
import { AUTH_DIR } from '../playwright.config'

export const IDS_FILE = path.join(AUTH_DIR, 'discovered-ids.json')
export const VISITOR_STATE = path.join(AUTH_DIR, 'portal-visitor.json')
