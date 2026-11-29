import { vi } from 'vitest'

import type { ProfilePhotoEvents, ProfilePhotoState } from './model'

export function aPhotoState(overrides: Partial<ProfilePhotoState> = {}): ProfilePhotoState {
  return {
    isLoading: false,
    displayName: 'Ana Souza',
    photoUrl: null,
    canUseProviderPhoto: true,
    canRemovePhoto: true,
    ...overrides,
  }
}

export function fakePhotoEvents() {
  return {
    handleUseProviderPhotoClick: vi.fn<() => void>(),
    handleRemovePhotoClick: vi.fn<() => void>(),
    handlePickFromGalleryClick: vi.fn<() => void>(),
    handleImagePicked: vi.fn<(file: File | null) => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ProfilePhotoEvents
}
