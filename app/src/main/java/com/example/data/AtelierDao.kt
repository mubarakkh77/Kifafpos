package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AtelierDao {

    // ==================== OBSERVE FLOWS ====================
    @Query("SELECT * FROM shop_settings WHERE id = 1 LIMIT 1")
    fun observeShopSettings(): Flow<ShopSettingsEntity?>

    @Query("SELECT * FROM staff ORDER BY id ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM tailors ORDER BY id ASC")
    fun observeTailors(): Flow<List<TailorEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM products ORDER BY modelNumber ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM retail_sales ORDER BY createdAtMillis DESC")
    fun observeRetailSales(): Flow<List<RetailSaleEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    // ==================== ONE-SHOT GETTERS ====================
    @Query("SELECT * FROM shop_settings WHERE id = 1 LIMIT 1")
    suspend fun getShopSettings(): ShopSettingsEntity?

    @Query("SELECT * FROM staff ORDER BY id ASC")
    suspend fun getStaffOnce(): List<StaffEntity>

    @Query("SELECT * FROM tailors ORDER BY id ASC")
    suspend fun getTailorsOnce(): List<TailorEntity>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT * FROM products ORDER BY modelNumber ASC")
    suspend fun getProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    suspend fun getOrdersOnce(): List<OrderEntity>

    @Query("SELECT * FROM retail_sales ORDER BY createdAtMillis DESC")
    suspend fun getRetailSalesOnce(): List<RetailSaleEntity>

    @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM deleted_bills ORDER BY deletedAtMillis DESC")
    suspend fun getDeletedBillsOnce(): List<DeletedBillEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    // ==================== UPSERTS ====================
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopSettings(settings: ShopSettingsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllStaff(staff: List<StaffEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTailor(tailor: TailorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTailors(tailors: List<TailorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllOrders(orders: List<OrderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRetailSale(sale: RetailSaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllRetailSales(sales: List<RetailSaleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllExpenses(expenses: List<ExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeletedBill(bill: DeletedBillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllDeletedBills(bills: List<DeletedBillEntity>)

    // ==================== DELETES & CLEARS ====================
    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteStaffById(id: String)

    @Query("DELETE FROM tailors WHERE id = :id")
    suspend fun deleteTailorById(id: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("DELETE FROM orders WHERE UPPER(invoiceNo) = UPPER(:invoiceNo)")
    suspend fun deleteOrderByInvoice(invoiceNo: String)

    @Query("DELETE FROM retail_sales WHERE UPPER(receiptNo) = UPPER(:receiptNo)")
    suspend fun deleteRetailSaleByReceipt(receiptNo: String)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Query("DELETE FROM deleted_bills")
    suspend fun clearDeletedBills()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM retail_sales")
    suspend fun clearRetailSales()

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM tailors")
    suspend fun clearTailors()

    @Query("DELETE FROM staff")
    suspend fun clearStaff()
}
