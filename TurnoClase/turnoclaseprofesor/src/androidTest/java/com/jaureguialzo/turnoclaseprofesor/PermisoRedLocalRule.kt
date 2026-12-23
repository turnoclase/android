// Rule que otorga ACCESS_LOCAL_NETWORK al paquete de la app antes de los tests.
// Solo necesario en Android 17 (SDK 37), donde el acceso a la red local está
// restringido para las apps que se orientan a SDK 37. En SDK 36 y anteriores el
// permiso no existe (o se otorga implícitamente) y esta rule no hace nada.
package com.jaureguialzo.turnoclaseprofesor

import androidx.test.rule.GrantPermissionRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.junit.rules.TestRule

class PermisoRedLocalRule : TestRule {
    override fun apply(base: Statement, description: Description): Statement {
        if (android.os.Build.VERSION.SDK_INT < 37) return base
        return GrantPermissionRule.grant(android.Manifest.permission.ACCESS_LOCAL_NETWORK)
            .apply(base, description)
    }
}
