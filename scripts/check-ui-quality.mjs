import { readFileSync, readdirSync, statSync } from 'node:fs'
import { dirname, join, relative, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const failures = []

function filesUnder(path, extension) {
  const result = []
  for (const entry of readdirSync(path)) {
    const full = join(path, entry)
    if (statSync(full).isDirectory()) result.push(...filesUnder(full, extension))
    else if (full.endsWith(extension)) result.push(full)
  }
  return result
}

function source(path) {
  return readFileSync(join(root, path), 'utf8')
}

function fail(path, message) {
  failures.push(`${path}: ${message}`)
}

const cssFiles = filesUnder(join(root, 'web/src'), '.css')
const cssSources = cssFiles.map((path) => [path, readFileSync(path, 'utf8')])
for (const [path, css] of cssSources) {
  for (const match of css.matchAll(/font-size:\s*(\d+(?:\.\d+)?)px/g)) {
    if (Number(match[1]) < 12) fail(relative(root, path), `font-size ${match[1]}px is below 12px`)
  }
  for (const match of css.matchAll(/transition:\s*([^;]+)/g)) {
    if (/^(?:all\b|\.?\d)/.test(match[1].trim())) fail(relative(root, path), `transition must name explicit properties: ${match[1].trim()}`)
  }
  for (const match of css.matchAll(/([^{}]+)\{([^{}]*)\}/g)) {
    const selector = match[1].trim()
    if (!/(?:\bbutton\b|\binput\b|\bselect\b|\btextarea\b|\.icon-button|\.secondary-action|\.secondary-command|\.primary-action|\.primary-button|\.danger-button|\.health-summary|\.topbar-system-link|\.system-subnav\s+a)/.test(selector)) continue
    for (const height of match[2].matchAll(/min-height:\s*(\d+(?:\.\d+)?)px/g)) {
      if (Number(height[1]) < 44) fail(relative(root, path), `${selector} has a ${height[1]}px interactive minimum height`)
    }
  }
}

const allCss = cssSources.map(([, css]) => css).join('\n')
const definedVariables = new Set([...allCss.matchAll(/(--[a-z0-9-]+)\s*:/gi)].map((match) => match[1]))
const usedVariables = new Set([...allCss.matchAll(/var\((--[a-z0-9-]+)/gi)].map((match) => match[1]))
for (const variable of usedVariables) {
  if (!definedVariables.has(variable)) fail('web/src', `undefined CSS custom property ${variable}`)
}

// 统一设计令牌防漂移校验：禁止旧暖灰、GitHub Dark、历史荧光绿与混用焦点蓝回流。
const tokens = JSON.parse(source('docs/design/tokens.json'))
const webIndexCss = source('web/src/index.css')
const expectedWebTokens = [
  ['--canvas', tokens.color.surface.canvas],
  ['--surface', tokens.color.surface.card],
  ['--surface-panel', tokens.color.surface.panel],
  ['--surface-raised', tokens.color.surface.elevated],
  ['--accent', tokens.color.accent.primary],
  ['--accent-strong', tokens.color.accent.strong],
  ['--accent-ink', tokens.color.accent.onPrimary],
  ['--text', tokens.color.text.primary],
]
for (const [varName, hex] of expectedWebTokens) {
  const pattern = new RegExp(`${varName}\\s*:\\s*${hex}`, 'i')
  if (!pattern.test(webIndexCss)) {
    fail('web/src/index.css', `${varName} must match docs/design/tokens.json (${hex})`)
  }
}

const forbiddenWebHexes = [
  '#388bfd',
  '#e4ff7a',
  '#f2f1eb',
  '#edece5',
  '#161b22',
  '#21262d',
  '#30363d',
  '#f0f6fc',
  '#8b949e',
  '#8ab4ff',
]
for (const [path, css] of cssSources) {
  const lower = css.toLowerCase()
  for (const hex of forbiddenWebHexes) {
    if (lower.includes(hex)) {
      fail(relative(root, path), `forbidden legacy hex ${hex}; use unified CSS tokens from web/src/index.css`)
    }
  }
}

const kotlinFiles = filesUnder(join(root, 'android/app/src/main/java'), '.kt')
for (const path of kotlinFiles) {
  const kotlin = readFileSync(path, 'utf8')
  const rel = relative(root, path)
  for (const match of kotlin.matchAll(/fontSize\s*=\s*(\d+(?:\.\d+)?)\.sp/g)) {
    if (Number(match[1]) < 12) fail(rel, `fontSize ${match[1]}sp is below 12sp`)
  }
  if (/0x[0-9a-f]{2}8ab4ff/i.test(kotlin)) {
    fail(rel, 'legacy blue accent 0xFF8AB4FF is forbidden; use unified mint MediaHubColors / TvColors tokens')
  }
  if (!rel.endsWith('MediaHubTheme.kt') && !rel.endsWith('TvDesignTokens.kt')) {
    if (/\bColor\(0x[0-9a-fA-F]{8}\)/.test(kotlin)) {
      fail(rel, 'raw Color(0x...) literal is forbidden outside MediaHubTheme.kt and TvDesignTokens.kt')
    }
  }
}

const androidTheme = source('android/app/src/main/java/com/mediahub/android/core/designsystem/MediaHubTheme.kt')
const androidTvTokens = source('android/app/src/main/java/com/mediahub/android/feature/tv/TvDesignTokens.kt')
const toComposeHex = (hex) => `0xFF${hex.slice(1).toUpperCase()}`
for (const [label, file, content, checks] of [
  [
    'MediaHubTheme.kt',
    'android/app/src/main/java/com/mediahub/android/core/designsystem/MediaHubTheme.kt',
    androidTheme,
    [
      ['Canvas', tokens.color.surface.canvas],
      ['Surface', tokens.color.surface.card],
      ['Accent', tokens.color.accent.primary],
      ['AccentGlow', tokens.color.accent.strong],
    ],
  ],
  [
    'TvDesignTokens.kt',
    'android/app/src/main/java/com/mediahub/android/feature/tv/TvDesignTokens.kt',
    androidTvTokens,
    [
      ['Canvas', tokens.color.surface.canvas],
      ['PrimaryAction', tokens.color.accent.primary],
      ['FocusBorder', tokens.color.accent.focusRing],
    ],
  ],
]) {
  for (const [prop, hex] of checks) {
    if (!content.includes(toComposeHex(hex))) {
      fail(file, `${label} ${prop} must match docs/design/tokens.json (${toComposeHex(hex)})`)
    }
  }
}

const workspace = source('web/src/features/search/SearchWorkspace.tsx')
if (!workspace.includes('className="skip-link"') || !workspace.includes('id="main-content"')) fail('web/src/features/search/SearchWorkspace.tsx', 'skip link and main target are required')
const workspaceCss = source('web/src/features/search/SearchWorkspace.css')
if (!/\.mobile-nav\s*\{[^}]*grid-template-columns:\s*repeat\(4,/s.test(workspaceCss)) fail('web/src/features/search/SearchWorkspace.css', 'mobile navigation must use four equal columns')

const login = source('web/src/features/auth/LoginScreen.tsx')
if (login.includes('autoFocus')) fail('web/src/features/auth/LoginScreen.tsx', 'mobile login must not autofocus')

const providerForm = source('web/src/features/settings/ProviderSettingsForm.tsx')
for (const input of providerForm.matchAll(/<input\b[\s\S]*?\/>/g)) {
  if (!/\bname=/.test(input[0])) fail('web/src/features/settings/ProviderSettingsForm.tsx', `provider input is missing name: ${input[0].slice(0, 80)}`)
}

const components = source('android/app/src/main/java/com/mediahub/android/core/designsystem/MediaHubComponents.kt')
if ((components.match(/heightIn\(min = 48\.dp\)/g) ?? []).length < 3) fail('android/app/src/main/java/com/mediahub/android/core/designsystem/MediaHubComponents.kt', 'buttons, segmented controls, and text fields require 48dp minimum height')

if (failures.length > 0) {
  console.error(`UI quality check failed (${failures.length})`)
  for (const failure of failures) console.error(`- ${failure}`)
  process.exit(1)
}

console.log(`UI quality check passed: ${cssFiles.length} CSS files and ${kotlinFiles.length} Kotlin files scanned`)
