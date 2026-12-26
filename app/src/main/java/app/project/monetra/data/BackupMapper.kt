package app.project.monetra.data

object BackupMapper {

    fun toBackupTransaction(
        transaction: TransactionEntity
    ): BackupTransaction {
        return BackupTransaction(
            type = transaction.type,
            amount = transaction.amount,
            category = transaction.category,
            description = transaction.description,
            dateMillis = transaction.dateMillis,
            source = transaction.source,
            createdAt = transaction.createdAt
        )
    }

    fun toTransactionEntity(
        backup: BackupTransaction
    ): TransactionEntity {
        return TransactionEntity(
            id = 0,
            type = backup.type,
            amount = backup.amount,
            category = backup.category,
            description = backup.description,
            dateMillis = backup.dateMillis,
            source = backup.source,
            createdAt = backup.createdAt
        )
    }
}
