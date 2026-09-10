package com.krilatokolo.wingeddriver.common.exceptions

import si.inova.kotlinova.core.outcome.CauseException

class Z21AppConflictException(cause: Throwable? = null) : CauseException(isProgrammersFault = false, cause = cause)
