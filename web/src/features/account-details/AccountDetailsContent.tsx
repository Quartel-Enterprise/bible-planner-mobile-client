import {
  CalendarCheck,
  ChevronDown,
  Clock,
  EllipsisVertical,
  Laptop,
  LoaderCircle,
  LogOut,
  MonitorSmartphone,
  Pencil,
  ShieldCheck,
  Smartphone,
  Tablet,
  type LucideIcon,
} from 'lucide-react'
import { useId, type ReactNode } from 'react'

import { RootSnackbarHost } from '@/components/RootSnackbar'
import { SheetDialog } from '@/components/SheetDialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { createdAtText, deviceDetailLine, lastLoginText, loginMethodText } from './format'
import type { AccountDetailsEvents, AccountDetailsState, AccountInfo, Device } from './model'

const formFactorIcons: Record<string, LucideIcon> = {
  phone: Smartphone,
  tablet: Tablet,
  computer: Laptop,
}

function Skeleton({ className }: { className: string }) {
  return <span aria-hidden className={cn('block animate-pulse rounded bg-muted', className)} />
}

function InfoRow({ icon: Icon, label, children }: { icon: LucideIcon; label: string; children: ReactNode }) {
  return (
    <div className="flex items-center gap-3.5 px-1 py-3">
      <Icon aria-hidden className="size-5 shrink-0 text-muted-foreground" />
      <div className="flex min-w-0 flex-col gap-0.5">
        <dt className="text-xs text-muted-foreground">{label}</dt>
        <dd className="truncate">{children}</dd>
      </div>
    </div>
  )
}

function AccountInfoSection({ info }: { info: AccountInfo }) {
  const messages = useMessages()
  const locale = useLocale()
  const strings = messages.account
  return (
    <dl>
      <InfoRow icon={ShieldCheck} label={strings.details.loginMethod}>
        {loginMethodText(info.loginMethod, strings)}
      </InfoRow>
      <InfoRow icon={Clock} label={strings.details.lastLogin}>
        {lastLoginText(info, messages, locale)}
      </InfoRow>
      <InfoRow icon={CalendarCheck} label={strings.details.createdAt}>
        {createdAtText(info, strings, locale)}
      </InfoRow>
    </dl>
  )
}

function SkeletonRows({ count }: { count: number }) {
  const { loading } = useMessages()
  return (
    <div role="status" aria-label={loading}>
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="flex items-center gap-3.5 px-1 py-3">
          <Skeleton className="size-6" />
          <span className="flex flex-1 flex-col gap-1.5">
            <Skeleton className="h-3 w-1/3" />
            <Skeleton className="h-4 w-3/5" />
          </span>
        </div>
      ))}
    </div>
  )
}

function DeviceMenu({ device, events }: { device: Device; events: AccountDetailsEvents }) {
  const { account: strings } = useMessages()
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button
          variant="ghost"
          size="icon"
          aria-label={`${strings.details.deviceOptions}, ${device.name}`}
          className="text-muted-foreground"
        >
          <EllipsisVertical aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem
          onSelect={() => {
            events.handleRenameDeviceClick(device.id)
          }}
        >
          <Pencil aria-hidden />
          {strings.details.rename}
        </DropdownMenuItem>
        <DropdownMenuItem
          variant="destructive"
          onSelect={() => {
            events.handleSignOutDeviceClick(device.id)
          }}
        >
          <LogOut aria-hidden />
          {strings.details.signOut}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

function DeviceRow({ device, events }: { device: Device; events: AccountDetailsEvents }) {
  const messages = useMessages()
  const locale = useLocale()
  const Icon = formFactorIcons[device.formFactor] ?? MonitorSmartphone
  return (
    <li className="flex items-center gap-3.5 px-1 py-2.5" aria-busy={device.isSigningOut}>
      <Icon aria-hidden className={cn('size-5 shrink-0 text-muted-foreground', device.isSigningOut && 'opacity-50')} />
      <div className={cn('flex min-w-0 flex-1 flex-col', device.isSigningOut && 'opacity-50')}>
        <span className="flex min-w-0 items-center gap-2">
          <span className="truncate">{device.name}</span>
          {device.isCurrentDevice && (
            <Badge variant="secondary" className="shrink-0 text-[0.65rem] font-semibold">
              {messages.account.details.thisDevice}
            </Badge>
          )}
        </span>
        <span className="truncate text-xs text-muted-foreground">{deviceDetailLine(device, messages, locale)}</span>
      </div>
      {device.isSigningOut ? (
        <span className="flex size-9 items-center justify-center">
          <LoaderCircle aria-hidden className="size-4 animate-spin text-muted-foreground" />
        </span>
      ) : (
        <DeviceMenu device={device} events={events} />
      )}
    </li>
  )
}

function DevicesSection({ state, events }: { state: AccountDetailsState; events: AccountDetailsEvents }) {
  const { account: strings } = useMessages()
  const listId = useId()
  const devices = state.devices
  return (
    <section className="flex flex-col">
      <button
        type="button"
        aria-expanded={state.isDevicesExpanded}
        aria-controls={listId}
        className="flex items-center gap-3.5 rounded-md px-1 py-3 text-left outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleToggleDevices()
        }}
      >
        <MonitorSmartphone aria-hidden className="size-5 shrink-0 text-muted-foreground" />
        <span className="flex flex-1 flex-col gap-0.5">
          <span>{strings.details.connectedDevices}</span>
          {devices ? (
            <span className="text-xs text-muted-foreground">{strings.details.devicesActive(devices.length)}</span>
          ) : (
            <Skeleton className="h-3 w-1/4" />
          )}
        </span>
        <ChevronDown
          aria-hidden
          className={cn('size-5 text-muted-foreground transition-transform', state.isDevicesExpanded && 'rotate-180')}
        />
      </button>
      <div id={listId} hidden={!state.isDevicesExpanded}>
        {devices ? (
          <ul>
            {devices.map((device) => (
              <DeviceRow key={device.id} device={device} events={events} />
            ))}
          </ul>
        ) : (
          <SkeletonRows count={2} />
        )}
      </div>
    </section>
  )
}

interface Props {
  state: AccountDetailsState | null
  events: AccountDetailsEvents
}

/*
 * Why: the account details sheet: how the account signs in, its last login and creation date, the connected devices
 * (each renamed or signed out from its menu) and the sign out row, which only a signed in account shows. Its snackbar
 * shows inside it, since the sheet is modal.
 */
export function AccountDetailsContent({ state, events }: Props) {
  const { account: strings } = useMessages()
  // Why: Done pops the route, so a second click before the stack's new state renders would pop the screen below too.
  const once = useOnce()
  return (
    <SheetDialog
      title={strings.details.title}
      doneLabel={strings.done}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state && (
        <div className="-my-2 flex flex-col divide-y">
          {state.isAccountInfoLoading ? (
            <SkeletonRows count={3} />
          ) : (
            state.accountInfo && <AccountInfoSection info={state.accountInfo} />
          )}
          <DevicesSection state={state} events={events} />
          {state.accountInfo && (
            <button
              type="button"
              className="flex items-center gap-3.5 rounded-md px-1 py-3.5 text-left text-destructive outline-none hover:bg-destructive/10 focus-visible:ring-[3px] focus-visible:ring-ring/50"
              onClick={() => {
                events.handleLogoutClick()
              }}
            >
              <LogOut aria-hidden className="size-5" />
              {strings.details.logout}
            </button>
          )}
        </div>
      )}
      <RootSnackbarHost />
    </SheetDialog>
  )
}
