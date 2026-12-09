package com.hj0128.moneybook.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.hj0128.moneybook.data.local.entity.AccountEntity
import com.hj0128.moneybook.data.local.entity.PerformanceExclusionEntity
import com.hj0128.moneybook.data.model.AccountBalance
import com.hj0128.moneybook.data.model.AccountType
import com.hj0128.moneybook.data.model.PerformanceDay
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM accounts ORDER BY sort_order ASC, id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    /**
     * 잔액은 따로 저장하지 않고 항상 거래에서 계산한다.
     * 잔액 컬럼을 두면 거래 수정/삭제 때마다 동기화가 어긋나 결국 틀린 숫자가 남는다.
     *
     * 한도 사용액도 같은 이유로 여기서 계산한다. 주기가 자산마다 달라서(매월/매년)
     * 이번 달과 올해 범위를 둘 다 받아 자산별로 골라 쓴다. 환불로 들어온 수입은 빼고(카드도 취소하면 한도가 돌아온다),
     * "실적에서 빼기"를 켠 지출은 그대로 센다. 실적에 안 잡힐 뿐 한도는 쓴 돈이다.
     *
     * 실적은 여기서 세지 않는다. 카드마다 세기 시작하는 날이 달라 [observePerformanceDays] 로 따로 센다.
     *
     * 순서는 화면에 놓이는 순서다. 상위 다음에 그 하위가 붙어 나온다.
     */
    @Query(
        """
        SELECT a.id AS id,
               a.name AS name,
               a.type AS type,
               a.color_argb AS color_argb,
               a.initial_balance AS initial_balance,
               a.limit_amount AS limit_amount,
               a.limit_period AS limit_period,
               a.parent_id AS parent_id,
               a.sort_order AS sort_order,
               CASE WHEN a.limit_amount IS NULL THEN 0 ELSE MAX(IFNULL((
                   SELECT SUM(
                       CASE
                           WHEN t.type = 'EXPENSE' THEN t.amount
                           WHEN t.excluded_from_performance = 0 THEN -t.amount
                           ELSE 0
                       END
                   )
                   FROM transactions AS t
                   WHERE t.account_id = a.id
                     AND t.type IN ('EXPENSE', 'INCOME')
                     AND t.date_epoch_day BETWEEN
                         (CASE a.limit_period WHEN 'YEAR' THEN :yearStart ELSE :monthStart END)
                         AND (CASE a.limit_period WHEN 'YEAR' THEN :yearEnd ELSE :monthEnd END)
               ), 0), 0) END AS limit_used,
               a.performance_target AS performance_target,
               a.performance_period AS performance_period,
               a.performance_steps AS performance_steps,
               0 AS performance_used,
               0 AS performance_prev,
               a.performance_start_day AS performance_start_day,
               a.performance_benefits AS performance_benefits,
               a.billing_day AS billing_day,
               a.statement_start_day AS statement_start_day,
               NULL AS billing_payment_day,
               0 AS billing_amount,
               a.linked_account_id AS linked_account_id,
               l.name AS linked_account_name,
               a.payment_account_id AS payment_account_id,
               a.performance_own_start AS performance_own_start,
               a.discount_rules AS discount_rules,
               -- 이번 달에 이 자산으로 쓴 돈(환불 뺀 값). 결제일을 안 적은 신용카드는 이것을 보여준다.
               IFNULL((
                   SELECT SUM(CASE t.type WHEN 'INCOME' THEN -t.amount ELSE t.amount END)
                   FROM transactions AS t
                   WHERE t.account_id = a.id
                     AND t.type IN ('EXPENSE', 'INCOME')
                     AND t.date_epoch_day BETWEEN :monthStart AND :monthEnd
               ), 0) AS month_spend,
               -- 연결 계좌가 있는 체크카드는 자기 잔액이 없다. 쓴 돈은 아래에서 그 계좌 쪽에 더한다.
               CASE WHEN a.linked_account_id IS NOT NULL THEN 0 ELSE
               a.initial_balance
                 + IFNULL((
                     SELECT SUM(CASE t.type WHEN 'INCOME' THEN t.amount ELSE -t.amount END)
                     FROM transactions AS t WHERE t.account_id = a.id
                   ), 0)
                 + IFNULL((
                     SELECT SUM(t.amount)
                     FROM transactions AS t WHERE t.to_account_id = a.id
                   ), 0)
                 -- 이 계좌에 연결된 체크카드로 오간 돈
                 + IFNULL((
                     SELECT SUM(CASE t.type WHEN 'INCOME' THEN t.amount ELSE -t.amount END)
                     FROM transactions AS t
                     JOIN accounts AS c ON c.id = t.account_id
                     WHERE c.linked_account_id = a.id
                   ), 0)
                 + IFNULL((
                     SELECT SUM(t.amount)
                     FROM transactions AS t
                     JOIN accounts AS c ON c.id = t.to_account_id
                     WHERE c.linked_account_id = a.id
                   ), 0)
               END AS balance
        FROM accounts AS a
        LEFT JOIN accounts AS p ON p.id = a.parent_id
        LEFT JOIN accounts AS l ON l.id = a.linked_account_id
        ORDER BY COALESCE(p.sort_order, a.sort_order) ASC,
                 COALESCE(a.parent_id, a.id) ASC,
                 a.parent_id IS NOT NULL ASC,
                 a.sort_order ASC, a.id ASC
        """
    )
    fun observeBalances(
        monthStart: Long,
        monthEnd: Long,
        yearStart: Long,
        yearEnd: Long,
    ): Flow<List<AccountBalance>>

    /**
     * 실적 자산의 날짜별 실적. 주기는 자산마다 시작일이 달라 쿼리 하나로 범위를 정할 수 없다.
     * 그래서 [from] 부터 날마다 더해 두고, 자산별 주기로 묶는 건 저장소가 맡는다.
     *
     * 어떤 돈을 실적으로 치는지는 여기서 정한다. 지출은 더하고 환불(수입)은 빼며,
     * 하나씩 뺀 내역과 뺄 카테고리(위 단계가 빠진 경우도)에 붙은 것은 세지 않는다.
     */
    @Query(
        """
        SELECT t.account_id AS account_id,
               t.date_epoch_day AS date_epoch_day,
               SUM(CASE t.type WHEN 'INCOME' THEN -t.amount ELSE t.amount END) AS amount
        FROM transactions AS t
        JOIN accounts AS a ON a.id = t.account_id
        LEFT JOIN categories AS c ON c.id = t.category_id
        LEFT JOIN categories AS p ON p.id = c.parent_id
        WHERE a.performance_target IS NOT NULL
          AND t.type IN ('EXPENSE', 'INCOME')
          AND t.date_epoch_day >= :from
          AND t.excluded_from_performance = 0
          AND NOT EXISTS (
              SELECT 1 FROM account_performance_exclusions AS e
              WHERE e.account_id = a.id
                AND e.category_id IN (t.category_id, c.parent_id, p.parent_id)
          )
        GROUP BY t.account_id, t.date_epoch_day
        """
    )
    fun observePerformanceDays(from: Long): Flow<List<PerformanceDay>>

    /**
     * 한 카드에 [end] 까지 쌓인 빚(갚기 전). 시작 잔액이 마이너스면 그만큼 처음부터 빚이다.
     * 지출과 카드에서 나간 이체는 더하고 환불(수입)은 뺀다. 카드로 들어온 이체(갚은 돈)는 여기 넣지 않는다.
     */
    @Query(
        """
        SELECT -IFNULL((SELECT initial_balance FROM accounts WHERE id = :accountId), 0)
             + IFNULL((
                 SELECT SUM(CASE type WHEN 'INCOME' THEN -amount ELSE amount END)
                 FROM transactions
                 WHERE account_id = :accountId AND date_epoch_day <= :end
               ), 0)
        """
    )
    fun observeCardOwedTo(accountId: Long, end: Long): Flow<Long>

    /** 한 카드로 [start] ~ [end] 에 쓴 돈(환불 뺀 값). 자산 상세에서 그 달 결제 금액을 셀 때. */
    @Query(
        """
        SELECT IFNULL(SUM(CASE type WHEN 'INCOME' THEN -amount ELSE amount END), 0)
        FROM transactions
        WHERE account_id = :accountId
          AND type IN ('EXPENSE', 'INCOME')
          AND date_epoch_day BETWEEN :start AND :end
        """
    )
    fun observeCardSpend(accountId: Long, start: Long, end: Long): Flow<Long>

    @Query("SELECT category_id FROM account_performance_exclusions WHERE account_id = :accountId")
    suspend fun excludedCategoryIds(accountId: Long): List<Long>

    @Query("DELETE FROM account_performance_exclusions WHERE account_id = :accountId")
    suspend fun clearExclusions(accountId: Long)

    @Insert
    suspend fun insertExclusions(rows: List<PerformanceExclusionEntity>)

    /** 뺄 카테고리를 통째로 바꾼다. 하나씩 넣고 빼는 것보다 수정 창의 체크 상태를 그대로 옮기기 쉽다. */
    @Transaction
    suspend fun replaceExclusions(accountId: Long, categoryIds: Set<Long>) {
        clearExclusions(accountId)
        insertExclusions(categoryIds.map { PerformanceExclusionEntity(accountId, it) })
    }

    /**
     * 그 가계부에서 쓴 자산과, 그 가계부에서 만든 자산. 자산 탭을 가계부별로 볼 때 고른다.
     * 거래가 없는 자산까지 모든 가계부에 보이면 다른 가계부 것이 섞여 보인다.
     */
    @Query(
        """
        SELECT account_id FROM transactions WHERE book_id = :bookId
        UNION SELECT to_account_id FROM transactions WHERE book_id = :bookId AND to_account_id IS NOT NULL
        UNION SELECT account_id FROM recurring WHERE book_id = :bookId
        UNION SELECT to_account_id FROM recurring WHERE book_id = :bookId AND to_account_id IS NOT NULL
        UNION SELECT id FROM accounts WHERE book_id = :bookId
        """
    )
    fun observeIdsUsedIn(bookId: Long): Flow<List<Long>>

    /** 가계부를 지울 때 그 가계부에서 만든 자산을 남는 가계부로 넘긴다. */
    @Query("UPDATE accounts SET book_id = :toBookId WHERE book_id = :fromBookId")
    suspend fun moveBook(fromBookId: Long, toBookId: Long)

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun findById(id: Long): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM accounts WHERE name = :name AND id != :excludeId")
    suspend fun countSameName(name: String, excludeId: Long): Int

    /**
     * 이 자산이 쓰인 거래 수. 이체는 출금/입금 어느 쪽이든 걸린다.
     *
     * 고정 지출도 센다. 아직 한 번도 들어가지 않은 고정 지출만 걸린 자산을 "쓰인 적 없음"으로 보고
     * 그냥 지우면, 외래키 CASCADE 로 고정 지출이 말없이 사라진다.
     */
    @Query(
        """
        SELECT (SELECT COUNT(*) FROM transactions
                WHERE account_id = :accountId OR to_account_id = :accountId)
             + (SELECT COUNT(*) FROM recurring
                WHERE account_id = :accountId OR to_account_id = :accountId)
        """
    )
    suspend fun countUsage(accountId: Long): Int

    /**
     * 이전했을 때 출금과 입금이 같아져 버리는 이체 수.
     *
     * 현금 -> 은행 이체가 있는데 현금을 지우고 은행으로 옮기면 은행 -> 은행이 된다.
     * 자산 간 이동이라는 뜻이 사라지므로 그대로 둘 수 없다. 몇 건인지 미리 알려준다.
     */
    @Query(
        """
        SELECT COUNT(*) FROM transactions
        WHERE type = 'TRANSFER'
          AND ((account_id = :fromId AND to_account_id = :toId)
            OR (account_id = :toId AND to_account_id = :fromId))
        """
    )
    suspend fun countSelfTransfersAfterMove(fromId: Long, toId: Long): Int

    @Query(
        """
        DELETE FROM transactions
        WHERE type = 'TRANSFER'
          AND ((account_id = :fromId AND to_account_id = :toId)
            OR (account_id = :toId AND to_account_id = :fromId))
        """
    )
    suspend fun deleteSelfTransfersAfterMove(fromId: Long, toId: Long)

    /** 옮기면 출금과 입금이 같아지는 고정 이체. 내역과 같은 이유로 남겨 둘 수 없다. */
    @Query(
        """
        DELETE FROM recurring
        WHERE type = 'TRANSFER'
          AND ((account_id = :fromId AND to_account_id = :toId)
            OR (account_id = :toId AND to_account_id = :fromId))
        """
    )
    suspend fun deleteSelfRecurringAfterMove(fromId: Long, toId: Long)

    @Query("UPDATE transactions SET account_id = :toId WHERE account_id = :fromId")
    suspend fun reassignOutgoing(fromId: Long, toId: Long)

    @Query("UPDATE recurring SET account_id = :toId WHERE account_id = :fromId")
    suspend fun reassignRecurringOutgoing(fromId: Long, toId: Long)

    @Query("UPDATE recurring SET to_account_id = :toId WHERE to_account_id = :fromId")
    suspend fun reassignRecurringIncoming(fromId: Long, toId: Long)

    @Query("UPDATE transactions SET to_account_id = :toId WHERE to_account_id = :fromId")
    suspend fun reassignIncoming(fromId: Long, toId: Long)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** [accountId] 를 연결 계좌로 쓰던 체크카드의 연결을 끊는다. 계좌를 지우거나 계좌가 아니게 바꿀 때. */
    @Query("UPDATE accounts SET linked_account_id = NULL WHERE linked_account_id = :accountId")
    suspend fun clearLinkedAccount(accountId: Long)

    @Query("UPDATE accounts SET payment_account_id = NULL WHERE payment_account_id = :accountId")
    suspend fun clearPaymentAccount(accountId: Long)

    /** [accountId] 를 체크카드 연결 계좌나 신용카드 결제 계좌로 쓰던 곳을 비운다. 계좌를 지우거나 계좌가 아니게 바꿀 때. */
    @Transaction
    suspend fun clearLinks(accountId: Long) {
        clearLinkedAccount(accountId)
        clearPaymentAccount(accountId)
    }

    /** 한 카드로 [start] ~ [end] 에 들어온 이체(카드값을 갚은 돈). 결제를 얼마나 했는지 셀 때. */
    @Query(
        """
        SELECT IFNULL(SUM(amount), 0) FROM transactions
        WHERE type = 'TRANSFER' AND to_account_id = :accountId
          AND date_epoch_day BETWEEN :start AND :end
        """
    )
    fun observeTransfersInto(accountId: Long, start: Long, end: Long): Flow<Long>

    /** 같은 부모 밑에서 맨 뒤에 붙일 정렬값. */
    @Query(
        """
        SELECT COALESCE(MAX(sort_order) + 1, 0) FROM accounts
        WHERE (:parentId IS NULL AND parent_id IS NULL) OR parent_id = :parentId
        """
    )
    suspend fun nextSortOrder(parentId: Long?): Int

    @Query("SELECT COUNT(*) FROM accounts WHERE parent_id = :accountId")
    suspend fun countChildren(accountId: Long): Int

    @Query("SELECT id FROM accounts WHERE parent_id = :accountId ORDER BY sort_order ASC, id ASC")
    suspend fun childIds(accountId: Long): List<Long>

    @Query("UPDATE accounts SET type = :type WHERE parent_id = :parentId")
    suspend fun updateChildrenType(parentId: Long, type: AccountType)

    @Query("UPDATE accounts SET parent_id = :parentId, type = :type, sort_order = :sortOrder WHERE id = :id")
    suspend fun moveUnder(id: Long, parentId: Long, type: AccountType, sortOrder: Int)

    @Query("UPDATE accounts SET sort_order = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    /** 넘겨준 순서대로 0,1,2... 를 다시 매긴다. 자세한 이유는 CategoryDao.applyOrder 참고. */
    @Transaction
    suspend fun applyOrder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> updateSortOrder(id, index) }
    }

    /**
     * 이전 후 삭제.
     *
     * account_id 는 NOT NULL 이라 카테고리처럼 비워둘 수 없고, 외래키가 CASCADE 라
     * 그냥 지우면 그 자산의 거래가 함께 사라진다. 반드시 옮긴 뒤에 지운다.
     *
     * 하위 자산은 거래째로 [toId] 밑으로 옮긴다(CategoryDao.deleteWithReassign 과 같다).
     * 하위 거래까지 [toId] 로 몰면 "A카드 결제"가 다른 카드 결제로 바뀌어 기록이 사실과 달라진다.
     */
    @Transaction
    suspend fun deleteWithReassign(accountId: Long, toId: Long?) {
        clearLinks(accountId)
        if (toId == null) {
            deleteById(accountId)
            return
        }
        deleteSelfTransfersAfterMove(accountId, toId)
        reassignOutgoing(accountId, toId)
        reassignIncoming(accountId, toId)
        deleteSelfRecurringAfterMove(accountId, toId)
        reassignRecurringOutgoing(accountId, toId)
        reassignRecurringIncoming(accountId, toId)
        moveChildren(accountId, toId)
        deleteById(accountId)
    }

    /**
     * 하위 자산을 [toParentId] 밑 맨 끝으로 옮긴다. 종류는 새 상위를 따른다.
     *
     * 부모 번호만 바꾸면 하위에서 쓰던 순서 번호(0,1..)가 새 상위의 하위 번호와 겹친다.
     */
    private suspend fun moveChildren(fromParentId: Long, toParentId: Long) {
        val type = findById(toParentId)?.type ?: return
        var next = nextSortOrder(toParentId)
        childIds(fromParentId).forEach { moveUnder(it, toParentId, type, next++) }
    }

    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)
}
