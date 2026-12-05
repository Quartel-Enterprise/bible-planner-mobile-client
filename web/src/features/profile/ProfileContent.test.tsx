import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import type { ProfileState } from './model'
import { ProfileContent } from './ProfileContent'
import { aProfile, aSignedInAccount, anAccount, fakeEvents } from './testData'

function renderContent(state: ProfileState | null, events = fakeEvents()) {
  render(<ProfileContent state={state} events={events} />)
  return events
}

function section(name: string): HTMLElement {
  return screen.getByRole('region', { name })
}

describe('ProfileContent', () => {
  it('shows a loading status before the first state', () => {
    renderContent(null)

    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  describe('account', () => {
    it('invites to sign in when logged out, through the ViewModel', () => {
      const events = renderContent(aProfile({ account: anAccount() }))

      expect(screen.getByText("You're not logged in")).toBeTruthy()
      fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

      expect(events.handleLoginClick).toHaveBeenCalledOnce()
    })

    it('opens the photo, the account and the profile editor from their own buttons', () => {
      const events = renderContent(aProfile({ account: aSignedInAccount() }))

      fireEvent.click(screen.getByRole('button', { name: 'Profile photo' }))
      fireEvent.click(screen.getByRole('button', { name: /Ana Souza/ }))
      fireEvent.click(screen.getByRole('button', { name: 'Edit profile' }))

      expect(events.handleAvatarClick).toHaveBeenCalledOnce()
      expect(events.handleAccountCardClick).toHaveBeenCalledOnce()
      expect(events.handleEditProfileClick).toHaveBeenCalledOnce()
      expect(screen.getByText('AS')).toBeTruthy()
    })

    it('shows the remote photo when there is one', () => {
      renderContent(aProfile({ account: aSignedInAccount({ photoUrl: 'https://example.com/ana.png' }) }))

      const photo = within(screen.getByRole('button', { name: 'Profile photo' })).getByRole('presentation')
      expect(photo.getAttribute('src')).toBe('https://example.com/ana.png')
    })

    it('explains a failed sign in without a sign in button', () => {
      renderContent(aProfile({ account: anAccount({ status: 'error' }) }))

      expect(screen.getByText('There was an error while logging in.')).toBeTruthy()
      expect(screen.queryByRole('button', { name: 'Sign in' })).toBeNull()
    })

    it('offers signing out and deleting the account only when signed in', () => {
      const events = renderContent(aProfile({ account: aSignedInAccount() }))

      fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
      fireEvent.click(screen.getByRole('button', { name: 'Delete account' }))

      expect(events.handleLogoutClick).toHaveBeenCalledOnce()
      expect(events.handleItemClick).toHaveBeenCalledWith('DELETE_ACCOUNT')
    })

    it('keeps them neutral, leaving red for the buttons that confirm in their dialogs', () => {
      renderContent(aProfile({ account: aSignedInAccount() }))

      for (const name of ['Sign out', 'Delete account']) {
        const button = screen.getByRole('button', { name })
        expect(button.outerHTML).not.toMatch(/(text|bg)-destructive/)
      }
    })

    it('offers editing the profile by name on the account card, and the annotations as a row', () => {
      const events = renderContent(aProfile({ account: aSignedInAccount() }))

      fireEvent.click(screen.getByRole('button', { name: 'Edit profile' }))
      fireEvent.click(screen.getByRole('button', { name: 'Annotations' }))

      expect(events.handleEditProfileClick).toHaveBeenCalledOnce()
      expect(events.handleItemClick).toHaveBeenCalledWith('ANNOTATIONS')
    })

    it('leaves them out when logged out', () => {
      renderContent(aProfile({ account: anAccount() }))

      expect(screen.queryByRole('button', { name: 'Sign out' })).toBeNull()
      expect(screen.queryByRole('button', { name: 'Delete account' })).toBeNull()
    })
  })

  describe('annotations', () => {
    it('summarizes them and opens them', () => {
      const events = renderContent(aProfile())

      fireEvent.click(screen.getByRole('button', { name: 'Annotations', description: '3 highlights · 1 saved · 0 notes' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('ANNOTATIONS')
    })
  })

  describe('pro', () => {
    it('invites a free user to become Pro', () => {
      const events = renderContent(aProfile({ subscription: 'free' }))

      fireEvent.click(within(section('Pro')).getByRole('button', { name: 'Become Pro' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('BECOME_PRO')
    })

    it('thanks a Pro user and opens the subscription', () => {
      const events = renderContent(aProfile({ subscription: 'pro' }))

      fireEvent.click(within(section('Pro')).getByRole('button', { name: "You're Pro" }))

      expect(events.handleProCardClick).toHaveBeenCalledOnce()
    })

    it('leaves the section out where the platform has no billing and donating is off', () => {
      renderContent(aProfile({ subscription: 'none', shouldShowDonateOption: false }))

      expect(screen.queryByRole('region', { name: 'Pro' })).toBeNull()
      expect(screen.queryByRole('region', { name: 'Pro & Support' })).toBeNull()
    })

    it('offers donating under one header with Pro', () => {
      const events = renderContent(aProfile({ shouldShowDonateOption: true }))

      fireEvent.click(within(section('Pro & Support')).getByRole('button', { name: 'Donate' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('DONATE')
    })
  })

  describe('preferences', () => {
    it('shows each preference with its value and opens it', () => {
      const events = renderContent(aProfile())
      const preferences = section('Preferences')

      const rows: [string, string, string][] = [
        ['Theme', 'Dark • Standard Contrast', 'THEME'],
        ['Language', 'English', 'APP_LANGUAGE'],
        ['Bible version', 'King James Version', 'BIBLE_VERSION'],
        ['Plan start date', 'Jan 5, 2026', 'EDIT_PLAN_START_DAY'],
        ['Study suggestion', 'Enabled · discreet banner', 'STUDY_SUGGESTION'],
      ]
      for (const [title, subtitle, type] of rows) {
        const row = within(preferences).getByRole('button', { name: title, description: subtitle })
        fireEvent.click(row)
        expect(events.handleItemClick).toHaveBeenLastCalledWith(type)
      }
    })

    it('shows placeholders, not values, while the preferences load', () => {
      renderContent(aProfile({ theme: null, language: null, isBibleVersionLoading: true, bibleVersionName: null }))

      expect(within(section('Preferences')).getByRole('button', { name: 'Theme' }).getAttribute('aria-describedby')).toBeNull()
      expect(screen.queryByText('English')).toBeNull()
    })
  })

  describe('support and app', () => {
    it('opens contact support and rates the app', () => {
      const events = renderContent(aProfile())

      fireEvent.click(screen.getByRole('button', { name: 'Contact support' }))
      fireEvent.click(screen.getByRole('button', { name: 'Rate the app' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('CONTACT_SUPPORT')
      expect(events.handleItemClick).toHaveBeenCalledWith('RATE_APP')
    })

    it('checks for updates where the shared state shows the row, and says when it is checking', () => {
      const events = renderContent(aProfile({ isCheckingForUpdate: true }))

      const row = screen.getByRole('button', { name: 'Check for updates', description: 'Checking…' })
      expect(row.getAttribute('aria-busy')).toBe('true')
      fireEvent.click(row)

      expect(events.handleItemClick).toHaveBeenCalledWith('CHECK_FOR_UPDATE')
    })

    it('leaves the update row out where the shared state hides it', () => {
      renderContent(aProfile({ isUpdateRowVisible: false }))

      expect(screen.queryByRole('button', { name: 'Check for updates' })).toBeNull()
      expect(screen.getByRole('button', { name: 'Release Notes', description: 'See what changed' })).toBeTruthy()
    })

    it('shows Instagram only where the remote config turns it on', () => {
      const events = renderContent(aProfile({ isInstagramLinkVisible: true }))

      fireEvent.click(within(section('Social')).getByRole('button', { name: 'Instagram' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('INSTAGRAM')
    })
  })

  describe('footer', () => {
    it('opens the legal pages and shows the version', () => {
      const events = renderContent(aProfile())

      fireEvent.click(screen.getByRole('button', { name: 'Privacy Policy' }))
      fireEvent.click(screen.getByRole('button', { name: 'Terms of Service' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('PRIVACY_POLICY')
      expect(events.handleItemClick).toHaveBeenCalledWith('TERMS')
      expect(screen.queryByRole('button', { name: 'Privacy options' })).toBeNull()
      expect(within(screen.getByRole('contentinfo')).getByText('Version 3.4.0')).toBeTruthy()
    })

    it('offers the privacy options where the consent form needs them', () => {
      const events = renderContent(aProfile({ isPrivacyOptionsVisible: true }))

      fireEvent.click(screen.getByRole('button', { name: 'Privacy options' }))

      expect(events.handleItemClick).toHaveBeenCalledWith('PRIVACY_OPTIONS')
    })
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <ProfileContent state={aProfile()} events={fakeEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('region', { name: 'Preferencias' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Tema', description: 'Oscuro • Contraste estándar' })).toBeTruthy()
  })
})
