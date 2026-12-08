package com.hj0128.moneybook.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hj0128.moneybook.data.book.LedgerBook
import com.hj0128.moneybook.data.model.CategorySortOrder
import com.hj0128.moneybook.data.model.DaySortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * 사용자가 고른 화면 설정. 거래 데이터가 아니라 취향이라 Room 이 아닌 DataStore 에 둔다.
 *
 * 정렬 순서 같은 건 한 번 고르면 계속 유지돼야 한다.
 * 앱을 껐다 켤 때마다 기본값으로 돌아가면 매번 다시 누르게 된다.
 */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.dataStore

    val daySortOrder: Flow<DaySortOrder> = dataStore.data.map { preferences ->
        // 저장된 값이 없거나 알 수 없는 값이면 기본값(최신순)으로 떨어진다.
        preferences[KEY_DAY_SORT_ORDER]
            ?.let { name -> runCatching { DaySortOrder.valueOf(name) }.getOrNull() }
            ?: DaySortOrder.NEWEST_FIRST
    }

    suspend fun setDaySortOrder(order: DaySortOrder) {
        dataStore.edit { preferences ->
            preferences[KEY_DAY_SORT_ORDER] = order.name
        }
    }

    val categorySortOrder: Flow<CategorySortOrder> = dataStore.data.map { preferences ->
        preferences[KEY_CATEGORY_SORT_ORDER]
            ?.let { name -> runCatching { CategorySortOrder.valueOf(name) }.getOrNull() }
            ?: CategorySortOrder.AMOUNT
    }

    suspend fun setCategorySortOrder(order: CategorySortOrder) {
        dataStore.edit { preferences ->
            preferences[KEY_CATEGORY_SORT_ORDER] = order.name
        }
    }

    /**
     * 배경화면 색(안드로이드 12+)을 앱 색으로 쓸지. 기본은 끔이다.
     * 수입 파랑·지출 빨강과 부딪히지 않는 앱 고유 색을 기본으로 보여준다.
     */
    val dynamicColor: Flow<Boolean> = dataStore.data.map { preferences -> preferences[KEY_DYNAMIC_COLOR] ?: false }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEY_DYNAMIC_COLOR] = enabled }
    }

    /**
     * 백업 파일을 마지막으로 만든 시각(epoch millis). 한 번도 안 했으면 null.
     * 예전에는 가계부마다 따로였다. 지금은 백업이 앱 전체라 첫 가계부 자리 하나만 쓴다.
     */
    fun lastBackupAt(bookId: Long): Flow<Long?> = dataStore.data.map { preferences -> preferences[lastBackupKey(bookId)] }

    suspend fun setLastBackupAt(bookId: Long, millis: Long) {
        dataStore.edit { preferences ->
            preferences[lastBackupKey(bookId)] = millis
        }
    }

    /**
     * 자산 탭을 지금 가계부에서 쓴 자산만 추려 볼지. 기본은 모든 자산이다.
     * 어느 쪽이든 잔액은 모든 가계부를 합친 실제 잔액이다. 추리는 것은 줄과 상세 내역뿐이다.
     */
    val assetsThisBookOnly: Flow<Boolean> = dataStore.data.map { it[KEY_ASSETS_THIS_BOOK] ?: false }

    suspend fun setAssetsThisBookOnly(on: Boolean) {
        dataStore.edit { it[KEY_ASSETS_THIS_BOOK] = on }
    }

    /** 첫 가계부는 여러 권을 쓰기 전의 키를 그대로 쓴다. 업데이트하면 "백업한 적 없음"으로 바뀌면 안 된다. */
    private fun lastBackupKey(bookId: Long) =
        if (bookId == LedgerBook.FIRST_ID) KEY_LAST_BACKUP_AT else longPreferencesKey("last_backup_at_$bookId")

    private companion object {
        val KEY_LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val KEY_DAY_SORT_ORDER = stringPreferencesKey("day_sort_order")
        val KEY_CATEGORY_SORT_ORDER = stringPreferencesKey("category_sort_order")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_ASSETS_THIS_BOOK = booleanPreferencesKey("assets_this_book_only")
    }
}
