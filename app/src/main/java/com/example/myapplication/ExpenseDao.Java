package com.example.myapplication;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ExpenseDao {
    @Insert
    void insert(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses WHERE category_id = :categoryId ORDER BY createdAt DESC")
    LiveData<List<Expense>> getByCategory(int categoryId);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses")
    LiveData<Double> getAllExpensesTotal();
}