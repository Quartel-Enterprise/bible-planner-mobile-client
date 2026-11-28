import { Info, Monitor, Moon, Sun } from 'lucide-react'
import { useId, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { Switch } from '@/components/ui/switch'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import type { ContrastKey, ThemeKey } from '@/i18n/messages'
import { ChoiceList } from './ChoiceList'
import { SyncToggle } from './SyncToggle'
import type { ThemeSelection, ThemeSelectionEvents } from './model'

const themeIcons: Record<ThemeKey, ReactNode> = {
  light: <Sun />,
  dark: <Moon />,
  system: <Monitor />,
}

const contrastKeys: readonly ContrastKey[] = ['standard', 'medium', 'high']

function isThemeKey(key: string): key is ThemeKey {
  return Object.hasOwn(themeIcons, key)
}

function DynamicColorsRow({ isOn, events }: { isOn: boolean; events: ThemeSelectionEvents }) {
  const { preferences: strings } = useMessages()
  const switchId = useId()
  return (
    <div className="flex items-center gap-2">
      <label htmlFor={switchId} className="flex-1 text-sm font-medium">
        {strings.dynamicColors}
      </label>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.dynamicColorsInfo}
        onClick={() => {
          events.handleDynamicColorsInfoClick()
        }}
      >
        <Info aria-hidden />
      </Button>
      <Switch
        id={switchId}
        checked={isOn}
        onCheckedChange={(checked) => {
          events.handleDynamicColorsToggle(checked)
        }}
      />
    </div>
  )
}

function ThemeSelectionForm({ state, events }: { state: ThemeSelection; events: ThemeSelectionEvents }) {
  const { preferences: strings } = useMessages()
  const appearanceId = useId()
  const contrastId = useId()
  const activeTheme = state.themes.find((option) => option.isActive)?.theme ?? ''
  const isDynamicColorsOn = state.isDynamicColorsOn ?? null
  return (
    <>
      <section aria-labelledby={appearanceId} className="flex flex-col gap-2">
        <h3 id={appearanceId} className="px-1 text-sm font-semibold text-muted-foreground">
          {strings.appearance}
        </h3>
        <ChoiceList
          label={strings.appearance}
          value={activeTheme}
          choices={state.themes.flatMap(({ theme }) =>
            isThemeKey(theme) ? [{ value: theme, label: strings.themes[theme], icon: themeIcons[theme] }] : [],
          )}
          onSelect={(theme) => {
            events.handleThemeSelect(theme)
          }}
        />
      </section>
      {/* Only where the shared state offers dynamic colors; there the contrast follows the wallpaper instead. */}
      {isDynamicColorsOn !== null && <DynamicColorsRow isOn={isDynamicColorsOn} events={events} />}
      {isDynamicColorsOn !== true && (
        <section aria-labelledby={contrastId} className="flex flex-col gap-2">
          <h3 id={contrastId} className="px-1 text-sm font-semibold text-muted-foreground">
            {strings.contrast}
          </h3>
          <SegmentedSwitch
            label={strings.contrast}
            value={state.selectedContrast}
            options={contrastKeys.map((contrast) => ({ value: contrast, label: strings.contrasts[contrast] }))}
            onChange={(contrast) => {
              events.handleContrastSelect(contrast)
            }}
          />
        </section>
      )}
      <SyncToggle
        isOn={state.isSyncEnabled}
        isLoggedIn={state.isLoggedIn}
        description={strings.themeSyncDescription}
        events={events}
      />
    </>
  )
}

/**
 * The theme sheet: light, dark or the system's scheme, the contrast, and saving the choice to the account. The page
 * repaints as soon as the ViewModel stores a choice; the sheet stays open until Done.
 */
export function ThemeSelectionContent({ state, events }: { state: ThemeSelection | null; events: ThemeSelectionEvents }) {
  const { preferences: strings } = useMessages()
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.themeTitle}
      doneLabel={strings.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state ? <ThemeSelectionForm state={state} events={events} /> : <LoadingState />}
    </SheetDialog>
  )
}
