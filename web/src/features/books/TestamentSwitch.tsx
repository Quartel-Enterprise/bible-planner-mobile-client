import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { useMessages } from '@/i18n/I18nProvider'

/**
 * All books, the Old or the New Testament; arrow keys move between them. The testaments' titles come from the shared
 * resources, falling back to the key if they couldn't be read.
 */
export function TestamentSwitch({
  testament,
  titles,
  onTestamentChange,
}: {
  testament: string
  titles: ReadonlyMap<string, string>
  onTestamentChange: (testament: string) => void
}) {
  const strings = useMessages().books
  return (
    <SegmentedSwitch
      label={strings.testament}
      value={testament}
      options={[
        { value: 'all', label: strings.testamentAll },
        { value: 'old', label: titles.get('old') ?? 'old' },
        { value: 'new', label: titles.get('new') ?? 'new' },
      ]}
      onChange={onTestamentChange}
    />
  )
}
