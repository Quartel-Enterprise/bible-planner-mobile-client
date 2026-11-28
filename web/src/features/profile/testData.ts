import { vi } from 'vitest'

import type { AnnotationsSummary, ProfileAccount, ProfileEvents, ProfileItemType, ProfileState } from './model'

export function anAccount(overrides: Partial<ProfileAccount> = {}): ProfileAccount {
  return { status: 'logged_out', displayName: null, email: null, photoUrl: null, ...overrides }
}

export function aSignedInAccount(overrides: Partial<ProfileAccount> = {}): ProfileAccount {
  return anAccount({ status: 'logged_in', displayName: 'Ana Souza', email: 'ana@example.com', ...overrides })
}

export function aSummary(overrides: Partial<AnnotationsSummary> = {}): AnnotationsSummary {
  return { highlightCount: 3, savedCount: 1, noteCount: 0, otherVersions: [], ...overrides }
}

export function aProfile(overrides: Partial<ProfileState> = {}): ProfileState {
  return {
    account: anAccount(),
    subscription: 'free',
    isProCardVisible: true,
    shouldShowDonateOption: false,
    isInstagramLinkVisible: false,
    theme: 'dark',
    colorScheme: 'standard_contrast',
    language: 'en',
    isBibleVersionLoading: false,
    bibleVersionName: 'King James Version',
    bibleDownloadProgress: null,
    isPlanStartDateLoading: false,
    planStartDate: '2026-01-05',
    studySuggestion: 'banner',
    annotations: aSummary(),
    currentDate: '2026-03-01',
    appVersion: '3.4.0',
    isUpdateRowVisible: true,
    isCheckingForUpdate: false,
    isPrivacyOptionsVisible: false,
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleItemClick: vi.fn<(type: ProfileItemType) => void>(),
    handleProCardClick: vi.fn<() => void>(),
    handleAccountCardClick: vi.fn<() => void>(),
    handleEditProfileClick: vi.fn<() => void>(),
    handleAvatarClick: vi.fn<() => void>(),
    handleLoginClick: vi.fn<() => void>(),
    handleLogoutClick: vi.fn<() => void>(),
  } satisfies ProfileEvents
}
