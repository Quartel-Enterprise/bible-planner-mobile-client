import { EditProfilePresenter } from 'bibleplanner-shared'

import { usePresenter } from '@/bridge/usePresenter'
import { EditProfileContent } from './EditProfileContent'

/** The edit profile sheet over the shared EditProfileViewModel, through its presenter. */
export function EditProfileDialog() {
  const presenter = usePresenter(() => new EditProfilePresenter())
  if (!presenter) return null
  return <EditProfileContent events={presenter} />
}
