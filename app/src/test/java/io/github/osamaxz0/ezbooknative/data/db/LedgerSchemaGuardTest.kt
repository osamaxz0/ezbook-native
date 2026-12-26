package io.github.osamaxz0.ezbooknative.data.db

import org.junit.Assert.assertEquals
import org.junit.Test
import java.lang.reflect.Modifier

/**
 * Fails the build when the mirror's on-disk schema moves without a version
 * bump, or a version bump lands with no migration.
 *
 * `LedgerDb` no longer falls back to a destructive migration from v5: a missing
 * migration throws at open instead of wiping a `local:*` ledger. That is loud,
 * but only on a device that upgrades — which is exactly the wrong place to find
 * out. This test makes the same omission loud at build time:
 *
 *  - change an entity's columns and this fails until the version is bumped;
 *  - bump [LedgerDb.SCHEMA_VERSION] and this fails until the frozen lists below
 *    are updated.
 *
 * Either way the fix is the same: add the `Migration` from the previous version
 * in `LedgerDb`, and check in the schema JSON a build writes to `app/schemas/`.
 */
class LedgerSchemaGuardTest {

    @Test
    fun schemaVersionIsPinned() {
        assertEquals(
            "LedgerDb.SCHEMA_VERSION changed. Write the Migration from the previous version, " +
                "update the frozen columns below, and commit the exported schema JSON.",
            5,
            LedgerDb.SCHEMA_VERSION,
        )
    }

    @Test
    fun txColumnsArePinned() = assertColumns(
        TxEntity::class.java,
        listOf(
            "scope", "id", "ym", "type", "time", "timeSequenceId", "utcOffset",
            "sourceAmount", "destinationAmount",
            "categoryId", "categoryName", "categoryColor", "categoryIconId", "categoryIconType",
            "accountName", "accountColor", "accountIconId", "accountIconType",
            "destinationAccountName", "destinationAccountColor", "destinationAccountIconId",
            "destinationAccountIconType",
            "sourceAccountId", "destinationAccountId",
            "sourceCurrency", "destinationCurrency",
            "comment", "editable", "latitude", "longitude",
        ),
    )

    @Test
    fun txTagColumnsArePinned() = assertColumns(
        TxTagEntity::class.java,
        listOf("scope", "txId", "tagId", "name", "hidden"),
    )

    @Test
    fun txPictureColumnsArePinned() = assertColumns(
        TxPictureEntity::class.java,
        listOf("scope", "txId", "pictureId", "originalUrl"),
    )

    @Test
    fun accountColumnsArePinned() = assertColumns(
        AccountEntity::class.java,
        listOf(
            "scope", "id", "ord", "name", "currency", "balanceMinor", "initialBalanceMinor",
            "isAsset", "isLiability", "hidden", "parentName", "parentId", "category", "comment",
            "type", "color", "iconId", "iconType",
        ),
    )

    @Test
    fun metaColumnsArePinned() = assertColumns(
        MetaEntity::class.java,
        listOf("scope", "key", "value"),
    )

    private fun assertColumns(entity: Class<*>, expected: List<String>) {
        val actual = entity.declaredFields
            .filterNot { it.isSynthetic || Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .sorted()
        assertEquals(
            "${entity.simpleName}'s columns changed. Bump LedgerDb.SCHEMA_VERSION, write the " +
                "Migration from the old version, and update this list.",
            expected.sorted(),
            actual,
        )
    }
}
