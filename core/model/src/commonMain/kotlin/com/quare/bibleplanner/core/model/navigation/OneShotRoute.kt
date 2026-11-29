package com.quare.bibleplanner.core.model.navigation

/*
 * Why: a route whose work ends as it pops (the photo crop uploads on confirm, the verse selection is cleared, the custom
 * color is removed), so it never goes into the forward stack: a browser's Forward button would otherwise open it again
 * over a finished job.
 */
interface OneShotRoute
