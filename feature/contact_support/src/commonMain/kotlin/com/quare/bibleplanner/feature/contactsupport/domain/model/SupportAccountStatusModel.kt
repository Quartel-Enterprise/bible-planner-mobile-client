package com.quare.bibleplanner.feature.contactsupport.domain.model

import com.quare.bibleplanner.core.user.domain.model.UserModel

// Why: not AccountStatusModel, which the profile's model is named too, and both reach Swift in the Shared framework.
sealed interface SupportAccountStatusModel {
    data object Loading : SupportAccountStatusModel

    data object LoggedOut : SupportAccountStatusModel

    data object Error : SupportAccountStatusModel

    data class LoggedIn(
        val user: UserModel,
    ) : SupportAccountStatusModel
}
