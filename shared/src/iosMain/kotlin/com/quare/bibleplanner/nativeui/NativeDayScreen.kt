package com.quare.bibleplanner.nativeui

// Why: the screen sends the root's width to its ViewModel as DayUiEvent.OnWidthClassChanged.
interface NativeDayScreen :
    NativeScreen,
    NativeWideLayoutAware
