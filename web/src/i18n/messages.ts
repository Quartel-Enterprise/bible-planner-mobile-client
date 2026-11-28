/** The languages the app ships, as BCP 47 tags (the Android resource folders values, values-pt-rBR, values-es). */
export const locales = ['en', 'pt-BR', 'es'] as const

export type Locale = (typeof locales)[number]

/** A string that changes with a count, like Android's plurals: one and other are all three languages need. */
export type Plural = (count: number) => string

/** The reading plan's motivation messages, by the key ReadingPlanPresenter gives (without the book milestones). */
export type MotivationKey =
  | 'overall_zero'
  | 'overall_early_start'
  | 'overall_building_solid'
  | 'overall_approaching_third'
  | 'overall_past_thirty'
  | 'overall_halfway'
  | 'overall_more_than_half'
  | 'overall_three_quarters'
  | 'overall_final_stretch'
  | 'overall_almost_there'
  | 'overall_completed'
  | 'streak_1'
  | 'streak_3'
  | 'streak_7'
  | 'streak_14'
  | 'streak_30'
  | 'streak_100'
  | 'day_not_started'
  | 'day_started'
  | 'day_completed'
  | 'day_one_overdue'
  | 'day_multiple_overdue'
  | 'milestone_entered_new_testament'
  | 'milestone_first_book_completed'

/** The Plans tab. Book names aren't here: they come from the shared resources through loadBookNames(). */
export interface ReadingPlanMessages {
  planOrder: string
  orderChronological: string
  orderBooks: string
  progressTitle: string
  progressDaysCompleted: (read: number, total: number) => string
  progressDaysRemaining: (remaining: number) => string
  streakDays: Plural
  noReadForDays: Plural
  weekNumber: (week: number) => string
  weekProgressSummary: (read: number, total: number) => string
  dayNumber: (day: number) => string
  dayRead: (day: number) => string
  todayBadge: string
  chipOverdue: string
  heroKicker: { new: string; today: string; ahead: string; behind: string; caughtUp: string }
  heroTomorrowDay: (day: number) => string
  heroNextDay: (day: number) => string
  heroDayOfTotal: (day: number, total: number) => string
  heroBehindDay: (day: number, date: string) => string
  heroCaughtUpNote: string
  heroNewNote: string
  heroSkipToToday: (day: number, reading: string) => string
  daysAheadNote: Plural
  daysBehindReassure: Plural
  markAsRead: string
  doneTitle: string
  doneSubtitle: Plural
  section: { current: string; currentBehind: string; upcoming: string; completed: string }
  seeMoreWeeks: Plural
  seeLess: string
  motivation: Record<MotivationKey, string>
  motivationOnlyOneBookLeft: (book: string) => string
  motivationBookCompleted: (book: string) => string
}

/*
 * The Books tab. Book names, group titles and testament titles aren't here: the names come localized in the state, and
 * the titles from the shared resources through loadBookTitles().
 */
export interface BooksMessages {
  search: string
  searchPlaceholder: string
  clearSearch: string
  testament: string
  testamentAll: string
  filter: string
  filterOptions: Record<BookFilterKey, string>
  viewOptions: string
  layout: string
  layoutOptions: Record<BookLayoutKey, string>
  sortBy: string
  sortOptions: Record<BookSortKey, string>
  favorite: string
  completed: string
  progress: (chapters: string, percentage: string) => string
  booksCount: Plural
  emptyTitle: string
  emptyMessage: string
}

/** The filters, layouts and sort orders, by the keys BooksPresenter gives. */
export type BookFilterKey = 'only_read' | 'only_unread' | 'favorites'
export type BookLayoutKey = 'list' | 'grid'
export type BookSortKey = 'alphabetical_ascending' | 'alphabetical_descending'

/** The day screen, from the SwiftUI screen's Day.strings and Day.stringsdict. */
export interface DayMessages {
  dayTitle: (day: number) => string
  weekTitle: (week: number) => string
  back: string
  askAi: string
  markDayRead: string
  markDayUnread: string
  passagesSection: string
  passagesProgress: (read: number, total: number) => string
  versesRange: (start: number, end: number) => string
  statusRead: string
  statusUnread: string
  markPassageRead: (passage: string) => string
  markPassageUnread: (passage: string) => string
  openChapterHint: string
  studyTitle: string
  studySubtitle: string
  plannedReadDate: string
  completedDate: string
  noDateSet: string
  editCompletedDate: string
  selectTime: string
  notes: string
  notesPlaceholder: string
  clearNotes: string
  nothingToDelete: string
  failedToToggleChapter: string
  ok: string
  cancel: string
  done: string
}

/** The confirmation before a day's notes are deleted, from android/feature/delete_notes' strings.xml. */
export interface DeleteNotesMessages {
  title: string
  message: string
  cancel: string
  confirm: string
}

/** What a route the web doesn't draw yet shows, with a way back. */
export interface UnsupportedRouteMessages {
  title: string
  message: string
  back: string
}

/** The reader (a Bible chapter), from the SwiftUI reader's Read.strings. */
export interface ReadMessages {
  back: string
  chapterTitle: (book: string, chapter: number) => string
  readerAppearance: string
  chapterStudy: string
  changeBibleVersion: string
  previousChapter: string
  nextChapter: string
  markAsRead: string
  statusRead: string
  markAsUnreadHint: string
  highlighted: string
  openNote: string
  studyCardTitle: string
  studyCardSubtitle: string
  studyCardSubtitleWithChapter: (chapter: string) => string
  unknownError: string
  retry: string
  chapterNotDownloaded: (book: string, chapter: number, version: string) => string
  downloadVersion: string
  downloadVersionWithSize: (size: string) => string
  downloadingProgress: (percent: string) => string
  pausedProgress: (percent: string) => string
  resumeDownload: string
  sizeProgress: (downloaded: string, total: string) => string
  statusWithSize: (status: string, size: string) => string
  manageBibleVersions: string
}

/** Every user-facing string of the React app. A missing translation is a type error. */
export interface Messages {
  appName: string
  loading: string
  tabs: {
    plans: string
    books: string
    profile: string
  }
  error: {
    message: string
    retry: string
  }
  readingPlan: ReadingPlanMessages
  books: BooksMessages
  day: DayMessages
  deleteNotes: DeleteNotesMessages
  unsupportedRoute: UnsupportedRouteMessages
  read: ReadMessages
}

function plural(locale: Locale, one: (count: number) => string, other: (count: number) => string): Plural {
  const rules = new Intl.PluralRules(locale)
  return (count) => (rules.select(count) === 'one' ? one(count) : other(count))
}

/*
 * Why: the same translations the other UIs use: appName from androidApp's app_name, the tabs from
 * feature/main's strings.xml, loading from android/designsystem's progress_dialog_loading, the error from
 * feature/paywall's error_unknown and feature/chat's chat_retry, and readingPlan from android/feature/reading_plan's
 * strings.xml (planOrder from the SwiftUI screen's ReadingPlan.strings), books from android/feature/books'
 * strings.xml (the view options, completed, progress, count and empty state from the SwiftUI screen's Books.strings),
 * day from the SwiftUI screen's Day.strings and Day.stringsdict, and deleteNotes from android/feature/delete_notes'
 * strings.xml. The unsupported route's title extends feature/release_notes' release_notes_tag_upcoming ("Not available
 * yet"), and its message and back come from the web and Day.strings. read comes from the SwiftUI reader's Read.strings.
 */
export const messages: Record<Locale, Messages> = {
  en: {
    appName: 'Bible Planner',
    loading: 'Loading',
    tabs: { plans: 'Plans', books: 'Books', profile: 'Profile' },
    error: { message: 'Something went wrong. Please try again.', retry: 'Try again' },
    readingPlan: {
      planOrder: 'Reading order',
      orderChronological: 'Chronological Order',
      orderBooks: 'Book Order',
      progressTitle: 'Plan progress',
      progressDaysCompleted: (read, total) => `${String(read)} of ${String(total)} days`,
      progressDaysRemaining: (remaining) => `${String(remaining)} days remaining`,
      streakDays: plural(
        'en',
        (n) => `${String(n)} day in a row`,
        (n) => `${String(n)} days in a row`,
      ),
      noReadForDays: plural(
        'en',
        (n) => `No reading for ${String(n)} day`,
        (n) => `No reading for ${String(n)} days`,
      ),
      weekNumber: (week) => `Week ${String(week)}`,
      weekProgressSummary: (read, total) => `${String(read)} of ${String(total)} days`,
      dayNumber: (day) => `Day ${String(day)}`,
      dayRead: (day) => `Day ${String(day)} read`,
      todayBadge: 'Today',
      chipOverdue: 'Overdue',
      heroKicker: {
        new: 'Your first reading',
        today: "Today's reading",
        ahead: "You're ahead",
        behind: 'Pick up where you left off',
        caughtUp: "You're up to date",
      },
      heroTomorrowDay: (day) => `Tomorrow · Day ${String(day)}`,
      heroNextDay: (day) => `Next · Day ${String(day)}`,
      heroDayOfTotal: (day, total) => `Day ${String(day)} of ${String(total)}`,
      heroBehindDay: (day, date) => `Day ${String(day)} · ${date}`,
      heroCaughtUpNote: 'All caught up! You have already read everything planned for today.',
      heroNewNote: 'Welcome! One chapter at a time — you can do this.',
      heroSkipToToday: (day, reading) => `Skip to today · Day ${String(day)} (${reading})`,
      daysAheadNote: plural(
        'en',
        (n) => `You're ${String(n)} day ahead of plan. Keep your pace.`,
        (n) => `You're ${String(n)} days ahead of plan. Keep your pace.`,
      ),
      daysBehindReassure: plural(
        'en',
        (n) => `You're ${String(n)} day behind — no rush.`,
        (n) => `You're ${String(n)} days behind — no rush.`,
      ),
      markAsRead: 'Mark as read',
      doneTitle: 'Plan complete!',
      doneSubtitle: plural(
        'en',
        (n) => `What an achievement. ${String(n)} day in the Word.`,
        (n) => `What an achievement. ${String(n)} days in the Word.`,
      ),
      section: {
        current: 'This week',
        currentBehind: 'Pick up where you left off',
        upcoming: 'Up next',
        completed: 'Completed',
      },
      seeMoreWeeks: plural(
        'en',
        (n) => `See ${String(n)} more week`,
        (n) => `See ${String(n)} more weeks`,
      ),
      seeLess: 'See less',
      motivation: {
        overall_zero: 'Every journey starts with one page.',
        overall_early_start: 'Great start! The habit is forming.',
        overall_building_solid: "You're building something solid.",
        overall_approaching_third: 'Almost a third done. Keep going!',
        overall_past_thirty: 'Over 30% — impressive.',
        overall_halfway: 'Halfway there!',
        overall_more_than_half: 'Past the halfway mark. Consistency wins.',
        overall_three_quarters: "Three quarters done. Don't stop now.",
        overall_final_stretch: 'The final stretch is near.',
        overall_almost_there: 'Almost there. One last push!',
        overall_completed: 'Plan complete! What an achievement.',
        streak_1: 'First day — the hardest part is over.',
        streak_3: '3 days in a row. The habit is forming.',
        streak_7: "A whole week. You're consistent!",
        streak_14: 'Two weeks straight. What discipline!',
        streak_30: 'A month of faithfulness. Extraordinary.',
        streak_100: '100 days. This is life-changing.',
        day_not_started: "Today hasn't happened yet — there's still time.",
        day_started: 'You started your day in the Word.',
        day_completed: "Today's mission done!",
        day_one_overdue: 'Starting over takes courage too.',
        day_multiple_overdue: 'No guilt — get back to your rhythm.',
        milestone_entered_new_testament: "You've reached the New Testament!",
        milestone_first_book_completed: 'First book completed in the plan!',
      },
      motivationOnlyOneBookLeft: (book) => `Only ${book} left to go.`,
      motivationBookCompleted: (book) => `You finished ${book}. Next chapter!`,
    },
    books: {
      search: 'Search',
      searchPlaceholder: 'Search book...',
      clearSearch: 'Clear search',
      testament: 'Testament',
      testamentAll: 'All',
      filter: 'Filter',
      filterOptions: { only_read: 'Read', only_unread: 'Unread', favorites: 'Favorites' },
      viewOptions: 'View Options',
      layout: 'Layout',
      layoutOptions: { list: 'List', grid: 'Grid' },
      sortBy: 'Sort By',
      sortOptions: {
        alphabetical_ascending: 'Alphabetical (A-Z)',
        alphabetical_descending: 'Alphabetical (Z-A)',
      },
      favorite: 'Favorite',
      completed: 'Completed',
      progress: (chapters, percentage) => `${chapters} chapters, ${percentage}`,
      booksCount: plural(
        'en',
        (n) => `${String(n)} book`,
        (n) => `${String(n)} books`,
      ),
      emptyTitle: 'No Books Found',
      emptyMessage: 'Try another search or turn off a filter.',
    },
    day: {
      dayTitle: (day) => `Day ${String(day)}`,
      weekTitle: (week) => `Week ${String(week)}`,
      back: 'Back',
      askAi: 'Ask the AI',
      markDayRead: 'Mark as Read',
      markDayUnread: 'Mark as Unread',
      passagesSection: 'Passages',
      passagesProgress: (read, total) =>
        `${String(read)} of ${String(total)} ${total === 1 ? 'passage read' : 'passages read'}`,
      versesRange: (start, end) => `Verses ${String(start)}–${String(end)}`,
      statusRead: 'Read',
      statusUnread: 'Unread',
      markPassageRead: (passage) => `Mark ${passage} as read`,
      markPassageUnread: (passage) => `Mark ${passage} as unread`,
      openChapterHint: 'Opens the chapter',
      studyTitle: 'Daily study',
      studySubtitle: "Overview of this day's passages",
      plannedReadDate: 'Planned Read Date',
      completedDate: 'Completed Date',
      noDateSet: 'No date set',
      editCompletedDate: 'Edit Completed Date',
      selectTime: 'Select Time',
      notes: 'Notes',
      notesPlaceholder: "Write your personal notes about the day's passages…",
      clearNotes: 'Clear Notes',
      nothingToDelete: "There's nothing to delete yet",
      failedToToggleChapter: 'Failed to toggle chapter read status',
      ok: 'OK',
      cancel: 'Cancel',
      done: 'Done',
    },
    deleteNotes: {
      title: 'Delete Notes',
      message: 'Are you sure you want to delete the notes for this day? This action cannot be undone.',
      cancel: 'Cancel',
      confirm: 'Delete',
    },
    unsupportedRoute: {
      title: 'Not available on the web yet',
      message: 'For now, this screen is only in the app.',
      back: 'Back',
    },
    read: {
      back: 'Back',
      chapterTitle: (book, chapter) => `${book} ${String(chapter)}`,
      readerAppearance: 'Reading Appearance',
      chapterStudy: 'Study',
      changeBibleVersion: 'Change Bible Version',
      previousChapter: 'Previous Chapter',
      nextChapter: 'Next Chapter',
      markAsRead: 'Mark as Read',
      statusRead: 'Read',
      markAsUnreadHint: 'Marks the chapter as unread',
      highlighted: 'Highlighted',
      openNote: 'Open Note',
      studyCardTitle: 'Study this chapter',
      studyCardSubtitle: 'Summary, context and reflections · AI',
      studyCardSubtitleWithChapter: (chapter) => `${chapter} · Summary, context and reflections · AI`,
      unknownError: 'An unknown error occurred.',
      retry: 'Retry',
      chapterNotDownloaded: (book, chapter, version) =>
        `You haven't downloaded “${book} ${String(chapter)}” in the “${version}” version yet.`,
      downloadVersion: 'Download',
      downloadVersionWithSize: (size) => `Download (${size})`,
      downloadingProgress: (percent) => `Downloading ${percent}`,
      pausedProgress: (percent) => `Paused ${percent}`,
      resumeDownload: 'Resume Download',
      sizeProgress: (downloaded, total) => `${downloaded} of ${total}`,
      statusWithSize: (status, size) => `${status} · ${size}`,
      manageBibleVersions: 'Manage Bible Versions',
    },
  },
  'pt-BR': {
    appName: 'Planner Bíblico',
    loading: 'Carregando',
    tabs: { plans: 'Planos', books: 'Livros', profile: 'Perfil' },
    error: { message: 'Algo deu errado. Por favor, tente novamente.', retry: 'Tentar novamente' },
    readingPlan: {
      planOrder: 'Ordem de leitura',
      orderChronological: 'Ordem Cronológica',
      orderBooks: 'Ordem dos Livros',
      progressTitle: 'Progresso do plano',
      progressDaysCompleted: (read, total) => `${String(read)} de ${String(total)} dias`,
      progressDaysRemaining: (remaining) => `${String(remaining)} dias restantes`,
      streakDays: plural(
        'pt-BR',
        (n) => `${String(n)} dia seguido`,
        (n) => `${String(n)} dias seguidos`,
      ),
      noReadForDays: plural(
        'pt-BR',
        (n) => `Sem leitura há ${String(n)} dia`,
        (n) => `Sem leitura há ${String(n)} dias`,
      ),
      weekNumber: (week) => `Semana ${String(week)}`,
      weekProgressSummary: (read, total) => `${String(read)} de ${String(total)} dias`,
      dayNumber: (day) => `Dia ${String(day)}`,
      dayRead: (day) => `Dia ${String(day)} lido`,
      todayBadge: 'Hoje',
      chipOverdue: 'Atrasado',
      heroKicker: {
        new: 'Sua primeira leitura',
        today: 'Leitura de hoje',
        ahead: 'Você está adiantado',
        behind: 'Continue de onde parou',
        caughtUp: 'Você está em dia',
      },
      heroTomorrowDay: (day) => `Amanhã · Dia ${String(day)}`,
      heroNextDay: (day) => `Próxima · Dia ${String(day)}`,
      heroDayOfTotal: (day, total) => `Dia ${String(day)} de ${String(total)}`,
      heroBehindDay: (day, date) => `Dia ${String(day)} · ${date}`,
      heroCaughtUpNote: 'Tudo em dia! Você já leu o que estava planejado para hoje.',
      heroNewNote: 'Bem-vindo! Um capítulo de cada vez — você consegue.',
      heroSkipToToday: (day, reading) => `Pular para hoje · Dia ${String(day)} (${reading})`,
      daysAheadNote: plural(
        'pt-BR',
        (n) => `Você está ${String(n)} dia à frente do plano. Siga no seu ritmo.`,
        (n) => `Você está ${String(n)} dias à frente do plano. Siga no seu ritmo.`,
      ),
      daysBehindReassure: plural(
        'pt-BR',
        (n) => `Você está ${String(n)} dia atrás — sem pressa.`,
        (n) => `Você está ${String(n)} dias atrás — sem pressa.`,
      ),
      markAsRead: 'Marcar como lido',
      doneTitle: 'Plano concluído!',
      doneSubtitle: plural(
        'pt-BR',
        (n) => `Que conquista. ${String(n)} dia na Palavra.`,
        (n) => `Que conquista. ${String(n)} dias na Palavra.`,
      ),
      section: {
        current: 'Esta semana',
        currentBehind: 'Continuar de onde parou',
        upcoming: 'A seguir',
        completed: 'Concluídas',
      },
      seeMoreWeeks: plural(
        'pt-BR',
        (n) => `Ver mais ${String(n)} semana`,
        (n) => `Ver mais ${String(n)} semanas`,
      ),
      seeLess: 'Ver menos',
      motivation: {
        overall_zero: 'Tudo começa com uma página.',
        overall_early_start: 'Ótimo começo! O hábito está nascendo.',
        overall_building_solid: 'Você está construindo algo sólido.',
        overall_approaching_third: 'Quase um terço concluído. Continue!',
        overall_past_thirty: 'Você já passou de 30%! Impressionante.',
        overall_halfway: 'Metade do caminho percorrido!',
        overall_more_than_half: 'Mais da metade. A consistência é sua.',
        overall_three_quarters: 'Três quartos concluídos. Não pare agora.',
        overall_final_stretch: 'A reta final está chegando.',
        overall_almost_there: 'Quase lá. Um último esforço!',
        overall_completed: 'Plano concluído! Que conquista.',
        streak_1: 'Primeiro dia — o mais difícil já passou.',
        streak_3: '3 dias seguidos. O hábito está começando.',
        streak_7: 'Uma semana inteira. Você é constante!',
        streak_14: 'Duas semanas sem parar. Que disciplina!',
        streak_30: 'Um mês de fidelidade. Extraordinário.',
        streak_100: '100 dias. Isso é transformação de vida.',
        day_not_started: 'Hoje ainda não foi — tem tempo.',
        day_started: 'Você começou o dia na Palavra.',
        day_completed: 'Missão do dia cumprida!',
        day_one_overdue: 'Recomeçar também é coragem.',
        day_multiple_overdue: 'Sem culpa — volte ao seu ritmo.',
        milestone_entered_new_testament: 'Você chegou ao Novo Testamento!',
        milestone_first_book_completed: 'Primeiro livro concluído no plano!',
      },
      motivationOnlyOneBookLeft: (book) => `Apenas ${book} pela frente.`,
      motivationBookCompleted: (book) => `Você terminou ${book}. Próximo capítulo!`,
    },
    books: {
      search: 'Pesquisar',
      searchPlaceholder: 'Pesquisar livro...',
      clearSearch: 'Limpar pesquisa',
      testament: 'Testamento',
      testamentAll: 'Todos',
      filter: 'Filtrar',
      filterOptions: { only_read: 'Lidos', only_unread: 'Não lidos', favorites: 'Favoritos' },
      viewOptions: 'Opções de exibição',
      layout: 'Layout',
      layoutOptions: { list: 'Lista', grid: 'Grade' },
      sortBy: 'Ordenar por',
      sortOptions: {
        alphabetical_ascending: 'Alfabética (A-Z)',
        alphabetical_descending: 'Alfabética (Z-A)',
      },
      favorite: 'Favorito',
      completed: 'Concluído',
      progress: (chapters, percentage) => `${chapters} capítulos, ${percentage}`,
      booksCount: plural(
        'pt-BR',
        (n) => `${String(n)} livro`,
        (n) => `${String(n)} livros`,
      ),
      emptyTitle: 'Nenhum livro encontrado',
      emptyMessage: 'Tente outra pesquisa ou desative um filtro.',
    },
    day: {
      dayTitle: (day) => `Dia ${String(day)}`,
      weekTitle: (week) => `Semana ${String(week)}`,
      back: 'Voltar',
      askAi: 'Pergunte à IA',
      markDayRead: 'Marcar como lido',
      markDayUnread: 'Marcar como não lido',
      passagesSection: 'Passagens',
      passagesProgress: (read, total) =>
        `${String(read)} de ${String(total)} ${total === 1 ? 'passagem lida' : 'passagens lidas'}`,
      versesRange: (start, end) => `Versículos ${String(start)}–${String(end)}`,
      statusRead: 'Lido',
      statusUnread: 'Não lido',
      markPassageRead: (passage) => `Marcar ${passage} como lido`,
      markPassageUnread: (passage) => `Marcar ${passage} como não lido`,
      openChapterHint: 'Abre o capítulo',
      studyTitle: 'Estudo do dia',
      studySubtitle: 'Visão geral das passagens deste dia',
      plannedReadDate: 'Data de leitura programada',
      completedDate: 'Data de conclusão',
      noDateSet: 'Nenhuma data definida',
      editCompletedDate: 'Editar data de conclusão',
      selectTime: 'Selecionar hora',
      notes: 'Notas',
      notesPlaceholder: 'Escreva suas notas pessoais sobre as passagens do dia…',
      clearNotes: 'Limpar notas',
      nothingToDelete: 'Não há nada para deletar ainda',
      failedToToggleChapter: 'Falha ao alternar o status de leitura do capítulo',
      ok: 'OK',
      cancel: 'Cancelar',
      done: 'Concluir',
    },
    deleteNotes: {
      title: 'Excluir Notas',
      message: 'Tem certeza de que deseja excluir as notas deste dia? Esta ação não pode ser desfeita.',
      cancel: 'Cancelar',
      confirm: 'Excluir',
    },
    unsupportedRoute: {
      title: 'Não disponível na web ainda',
      message: 'Por enquanto, esta tela só está no app.',
      back: 'Voltar',
    },
    read: {
      back: 'Voltar',
      chapterTitle: (book, chapter) => `${book} ${String(chapter)}`,
      readerAppearance: 'Aparência da Leitura',
      chapterStudy: 'Estudo',
      changeBibleVersion: 'Mudar Versão da Bíblia',
      previousChapter: 'Capítulo Anterior',
      nextChapter: 'Próximo Capítulo',
      markAsRead: 'Marcar como Lido',
      statusRead: 'Lido',
      markAsUnreadHint: 'Marca o capítulo como não lido',
      highlighted: 'Destacado',
      openNote: 'Abrir Anotação',
      studyCardTitle: 'Estudar este capítulo',
      studyCardSubtitle: 'Resumo, contexto e reflexões · IA',
      studyCardSubtitleWithChapter: (chapter) => `${chapter} · Resumo, contexto e reflexões · IA`,
      unknownError: 'Ocorreu um erro desconhecido.',
      retry: 'Tentar Novamente',
      chapterNotDownloaded: (book, chapter, version) =>
        `Você ainda não baixou “${book} ${String(chapter)}” na versão “${version}”.`,
      downloadVersion: 'Baixar',
      downloadVersionWithSize: (size) => `Baixar (${size})`,
      downloadingProgress: (percent) => `Baixando ${percent}`,
      pausedProgress: (percent) => `Pausado ${percent}`,
      resumeDownload: 'Continuar Download',
      sizeProgress: (downloaded, total) => `${downloaded} de ${total}`,
      statusWithSize: (status, size) => `${status} · ${size}`,
      manageBibleVersions: 'Gerenciar Versões da Bíblia',
    },
  },
  es: {
    appName: 'Planner Bíblico',
    loading: 'Cargando',
    tabs: { plans: 'Planes', books: 'Libros', profile: 'Perfil' },
    error: { message: 'Algo salió mal. Por favor, inténtalo de nuevo.', retry: 'Intentar de nuevo' },
    readingPlan: {
      planOrder: 'Orden de lectura',
      orderChronological: 'Orden Cronológico',
      orderBooks: 'Orden de los Libros',
      progressTitle: 'Progreso del plan',
      progressDaysCompleted: (read, total) => `${String(read)} de ${String(total)} días`,
      progressDaysRemaining: (remaining) => `${String(remaining)} días restantes`,
      streakDays: plural(
        'es',
        (n) => `${String(n)} día seguido`,
        (n) => `${String(n)} días seguidos`,
      ),
      noReadForDays: plural(
        'es',
        (n) => `Sin lectura hace ${String(n)} día`,
        (n) => `Sin lectura hace ${String(n)} días`,
      ),
      weekNumber: (week) => `Semana ${String(week)}`,
      weekProgressSummary: (read, total) => `${String(read)} de ${String(total)} días`,
      dayNumber: (day) => `Día ${String(day)}`,
      dayRead: (day) => `Día ${String(day)} leído`,
      todayBadge: 'Hoy',
      chipOverdue: 'Atrasado',
      heroKicker: {
        new: 'Tu primera lectura',
        today: 'Lectura de hoy',
        ahead: 'Vas adelantado',
        behind: 'Continúa donde lo dejaste',
        caughtUp: 'Estás al día',
      },
      heroTomorrowDay: (day) => `Mañana · Día ${String(day)}`,
      heroNextDay: (day) => `Próxima · Día ${String(day)}`,
      heroDayOfTotal: (day, total) => `Día ${String(day)} de ${String(total)}`,
      heroBehindDay: (day, date) => `Día ${String(day)} · ${date}`,
      heroCaughtUpNote: '¡Todo al día! Ya leíste todo lo planeado para hoy.',
      heroNewNote: '¡Bienvenido! Un capítulo a la vez — tú puedes.',
      heroSkipToToday: (day, reading) => `Saltar a hoy · Día ${String(day)} (${reading})`,
      daysAheadNote: plural(
        'es',
        (n) => `Vas ${String(n)} día adelantado. Sigue tu ritmo.`,
        (n) => `Vas ${String(n)} días adelantado. Sigue tu ritmo.`,
      ),
      daysBehindReassure: plural(
        'es',
        (n) => `Vas ${String(n)} día atrasado — sin prisa.`,
        (n) => `Vas ${String(n)} días atrasado — sin prisa.`,
      ),
      markAsRead: 'Marcar como leído',
      doneTitle: '¡Plan completado!',
      doneSubtitle: plural(
        'es',
        (n) => `Qué logro. ${String(n)} día en la Palabra.`,
        (n) => `Qué logro. ${String(n)} días en la Palabra.`,
      ),
      section: {
        current: 'Esta semana',
        currentBehind: 'Continúa donde lo dejaste',
        upcoming: 'A continuación',
        completed: 'Completadas',
      },
      seeMoreWeeks: plural(
        'es',
        (n) => `Ver ${String(n)} semana más`,
        (n) => `Ver ${String(n)} semanas más`,
      ),
      seeLess: 'Ver menos',
      motivation: {
        overall_zero: 'Todo empieza con una página.',
        overall_early_start: '¡Gran comienzo! El hábito está naciendo.',
        overall_building_solid: 'Estás construyendo algo sólido.',
        overall_approaching_third: 'Casi un tercio completado. ¡Sigue!',
        overall_past_thirty: '¡Ya pasaste el 30%! Impresionante.',
        overall_halfway: '¡Mitad del camino recorrido!',
        overall_more_than_half: 'Más de la mitad. La constancia es tuya.',
        overall_three_quarters: 'Tres cuartos completados. No pares ahora.',
        overall_final_stretch: 'La recta final se acerca.',
        overall_almost_there: 'Casi lo logras. ¡Un último esfuerzo!',
        overall_completed: '¡Plan completado! Qué logro.',
        streak_1: 'Primer día — lo más difícil ya pasó.',
        streak_3: '3 días seguidos. El hábito está empezando.',
        streak_7: '¡Una semana entera. Eres constante!',
        streak_14: '¡Dos semanas sin parar. Qué disciplina!',
        streak_30: 'Un mes de fidelidad. Extraordinario.',
        streak_100: '100 días. Esto es transformación de vida.',
        day_not_started: 'Hoy aún no — hay tiempo.',
        day_started: 'Empezaste el día en la Palabra.',
        day_completed: '¡Misión del día cumplida!',
        day_one_overdue: 'Volver también es valentía.',
        day_multiple_overdue: 'Sin culpa — vuelve a tu ritmo.',
        milestone_entered_new_testament: '¡Llegaste al Nuevo Testamento!',
        milestone_first_book_completed: '¡Primer libro completado en el plan!',
      },
      motivationOnlyOneBookLeft: (book) => `Solo queda ${book}.`,
      motivationBookCompleted: (book) => `Terminaste ${book}. ¡Próximo capítulo!`,
    },
    books: {
      search: 'Buscar',
      searchPlaceholder: 'Buscar libro...',
      clearSearch: 'Borrar búsqueda',
      testament: 'Testamento',
      testamentAll: 'Todos',
      filter: 'Filtrar',
      filterOptions: { only_read: 'Leídos', only_unread: 'No leídos', favorites: 'Favoritos' },
      viewOptions: 'Opciones de visualización',
      layout: 'Diseño',
      layoutOptions: { list: 'Lista', grid: 'Cuadrícula' },
      sortBy: 'Ordenar por',
      sortOptions: {
        alphabetical_ascending: 'Alfabética (A-Z)',
        alphabetical_descending: 'Alfabética (Z-A)',
      },
      favorite: 'Favorito',
      completed: 'Completado',
      progress: (chapters, percentage) => `${chapters} capítulos, ${percentage}`,
      booksCount: plural(
        'es',
        (n) => `${String(n)} libro`,
        (n) => `${String(n)} libros`,
      ),
      emptyTitle: 'No se encontraron libros',
      emptyMessage: 'Prueba otra búsqueda o desactiva un filtro.',
    },
    day: {
      dayTitle: (day) => `Día ${String(day)}`,
      weekTitle: (week) => `Semana ${String(week)}`,
      back: 'Volver',
      askAi: 'Pregúntale a la IA',
      markDayRead: 'Marcar como leído',
      markDayUnread: 'Marcar como no leído',
      passagesSection: 'Pasajes',
      passagesProgress: (read, total) =>
        `${String(read)} de ${String(total)} ${total === 1 ? 'pasaje leído' : 'pasajes leídos'}`,
      versesRange: (start, end) => `Versículos ${String(start)}–${String(end)}`,
      statusRead: 'Leído',
      statusUnread: 'No leído',
      markPassageRead: (passage) => `Marcar ${passage} como leído`,
      markPassageUnread: (passage) => `Marcar ${passage} como no leído`,
      openChapterHint: 'Abre el capítulo',
      studyTitle: 'Estudio del día',
      studySubtitle: 'Resumen de los pasajes de este día',
      plannedReadDate: 'Fecha de lectura programada',
      completedDate: 'Fecha de finalización',
      noDateSet: 'No hay fecha establecida',
      editCompletedDate: 'Editar fecha de finalización',
      selectTime: 'Seleccionar hora',
      notes: 'Notas',
      notesPlaceholder: 'Escribe tus notas personales sobre los pasajes del día…',
      clearNotes: 'Limpiar notas',
      nothingToDelete: 'No hay nada que eliminar todavía',
      failedToToggleChapter: 'No se pudo alternar el estado de lectura del capítulo',
      ok: 'Aceptar',
      cancel: 'Cancelar',
      done: 'Listo',
    },
    deleteNotes: {
      title: 'Eliminar Notas',
      message: '¿Estás seguro de que deseas eliminar las notas de este día? Esta acción no se puede deshacer.',
      cancel: 'Cancelar',
      confirm: 'Eliminar',
    },
    unsupportedRoute: {
      title: 'Aún no disponible en la web',
      message: 'Por ahora, esta pantalla solo está en la app.',
      back: 'Volver',
    },
    read: {
      back: 'Volver',
      chapterTitle: (book, chapter) => `${book} ${String(chapter)}`,
      readerAppearance: 'Apariencia de la Lectura',
      chapterStudy: 'Estudio',
      changeBibleVersion: 'Cambiar Versión de la Biblia',
      previousChapter: 'Capítulo Anterior',
      nextChapter: 'Capítulo Siguiente',
      markAsRead: 'Marcar como Leído',
      statusRead: 'Leído',
      markAsUnreadHint: 'Marca el capítulo como no leído',
      highlighted: 'Resaltado',
      openNote: 'Abrir Nota',
      studyCardTitle: 'Estudiar este capítulo',
      studyCardSubtitle: 'Resumen, contexto y reflexiones · IA',
      studyCardSubtitleWithChapter: (chapter) => `${chapter} · Resumen, contexto y reflexiones · IA`,
      unknownError: 'Ocurrió un error desconocido.',
      retry: 'Reintentar',
      chapterNotDownloaded: (book, chapter, version) =>
        `Aún no has descargado “${book} ${String(chapter)}” en la versión “${version}”.`,
      downloadVersion: 'Descargar',
      downloadVersionWithSize: (size) => `Descargar (${size})`,
      downloadingProgress: (percent) => `Descargando ${percent}`,
      pausedProgress: (percent) => `Pausado ${percent}`,
      resumeDownload: 'Reanudar Descarga',
      sizeProgress: (downloaded, total) => `${downloaded} de ${total}`,
      statusWithSize: (status, size) => `${status} · ${size}`,
      manageBibleVersions: 'Administrar Versiones de la Biblia',
    },
  },
}

/**
 * Picks the first of the browser's languages the app has, matching on the language alone (pt-PT gets pt-BR, es-MX
 * gets es), and English otherwise.
 */
export function resolveLocale(languages: readonly string[]): Locale {
  for (const language of languages) {
    const base = language.toLowerCase().split('-')[0]
    const match = locales.find((locale) => locale.toLowerCase().split('-')[0] === base)
    if (match) return match
  }
  return 'en'
}
