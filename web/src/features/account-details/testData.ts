import { vi } from 'vitest'

import type { AccountDetailsEvents, AccountDetailsState, AccountInfo, Device } from './model'

export function anAccountInfo(overrides: Partial<AccountInfo> = {}): AccountInfo {
  return {
    loginMethod: 'google',
    lastSignInDay: { kind: 'today', count: null, date: null },
    lastSignInDateTime: '2026-01-31T14:05:00',
    createdDate: '2025-03-09',
    ...overrides,
  }
}

export function aDevice(overrides: Partial<Device> = {}): Device {
  return {
    id: 'device-1',
    name: 'Pixel 9',
    formFactor: 'phone',
    isCurrentDevice: false,
    locationLine: 'Recife, Brazil',
    lastActive: { kind: 'minutes_ago', count: 3, date: null },
    isSigningOut: false,
    ...overrides,
  }
}

export function aState(overrides: Partial<AccountDetailsState> = {}): AccountDetailsState {
  return {
    isAccountInfoLoading: false,
    accountInfo: anAccountInfo(),
    devices: [aDevice({ id: 'this', name: 'Chrome on Mac', formFactor: 'computer', isCurrentDevice: true }), aDevice()],
    isDevicesExpanded: true,
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleToggleDevices: vi.fn<() => void>(),
    handleRenameDeviceClick: vi.fn<(deviceId: string) => void>(),
    handleSignOutDeviceClick: vi.fn<(deviceId: string) => void>(),
    handleLogoutClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies AccountDetailsEvents
}
