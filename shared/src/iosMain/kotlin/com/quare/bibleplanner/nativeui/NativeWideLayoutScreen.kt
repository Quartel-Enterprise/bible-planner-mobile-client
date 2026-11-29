package com.quare.bibleplanner.nativeui

/*
 * Why: the day, the reader and the chapter and day studies change with the shared root's width (LocalIsWideLayout):
 * the study panel opens beside the day or the reader, and the studies drop their top bar there. A pane screen that
 * takes the width is both a NativeScreen and NativeWideLayoutAware, which Swift can only return as one type.
 */
interface NativeWideLayoutScreen :
    NativeScreen,
    NativeWideLayoutAware
