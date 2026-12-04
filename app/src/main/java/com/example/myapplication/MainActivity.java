package com.example.myapplication;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ExpenseDatabase db;
    private TextView tvTotalAll;
    private ListView listViewCategories;
    private ArrayAdapter<String> adapter;
    private final List<String> displayList = new ArrayList<>();
    private List<CategoryTotal> currentCategories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = ExpenseDatabase.getDatabase(this);

        tvTotalAll = findViewById(R.id.tvTotalAll);
        listViewCategories = findViewById(R.id.listViewCategories);
        Button btnAddCategory = findViewById(R.id.btnAddCategory);
        Button btnAddExpense = findViewById(R.id.btnAddExpense);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        listViewCategories.setAdapter(adapter);

        db.expenseDao().getAllExpensesTotal().observe(this, total -> {
            double val = (total != null) ? total : 0.0;
            tvTotalAll.setText(String.format(Locale.US, "إجمالي المصاريف الكلي: %.2f", val));
        });

        db.categoryDao().getCategoriesWithTotal().observe(this, categories -> {
            currentCategories = (categories != null) ? categories : new ArrayList<>();
            displayList.clear();
            for (CategoryTotal item : currentCategories) {
                double remaining = item.budget - item.total;
                String row = String.format(
                        Locale.US,
                        "%s\nالمصروف: %.2f  |  الميزانية: %.2f  |  المتبقي: %.2f",
                        item.name, item.total, item.budget, remaining
                );
                displayList.add(row);
            }
            adapter.notifyDataSetChanged();
        });

        btnAddCategory.setOnClickListener(v -> showAddCategoryDialog());
        btnAddExpense.setOnClickListener(v -> showAddExpenseDialog());

        listViewCategories.setOnItemLongClickListener((parent, view, position, id) -> {
            CategoryTotal selected = currentCategories.get(position);
            new AlertDialog.Builder(this)
                    .setTitle("حذف التصنيف")
                    .setMessage("هل تريد حذف \"" + selected.name + "\" وجميع مصاريفه؟")
                    .setPositiveButton("حذف", (dialog, which) -> {
                        Category catToDelete = new Category(selected.name, selected.budget);
                        catToDelete.id = selected.id;
                        ExpenseDatabase.databaseWriteExecutor.execute(() ->
                                db.categoryDao().delete(catToDelete)
                        );
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
            return true;
        });
    }

    private void showAddCategoryDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        EditText etName = new EditText(this);
        etName.setHint("اسم التصنيف (مثلاً: طعام، مواصلات)");
        layout.addView(etName);

        EditText etBudget = new EditText(this);
        etBudget.setHint("الميزانية المخصصة");
        etBudget.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etBudget);

        new AlertDialog.Builder(this)
                .setTitle("تصنيف جديد")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String budgetStr = etBudget.getText().toString().trim();
                    if (name.isEmpty() || budgetStr.isEmpty()) {
                        Toast.makeText(this, "يرجى إدخال الاسم والميزانية", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double budget = Double.parseDouble(budgetStr);
                    ExpenseDatabase.databaseWriteExecutor.execute(() ->
                            db.categoryDao().insert(new Category(name, budget))
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showAddExpenseDialog() {
        if (currentCategories.isEmpty()) {
            Toast.makeText(this, "أضف تصنيفاً أولاً قبل إضافة مصروف", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        Spinner spinner = new Spinner(this);
        List<String> catNames = new ArrayList<>();
        for (CategoryTotal c : currentCategories) {
            catNames.add(c.name);
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, catNames);
        spinner.setAdapter(spinnerAdapter);
        layout.addView(spinner);

        EditText etTitle = new EditText(this);
        etTitle.setHint("وصف المصروف (مثلاً: غداء)");
        layout.addView(etTitle);

        EditText etAmount = new EditText(this);
        etAmount.setHint("المبلغ");
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etAmount);

        new AlertDialog.Builder(this)
                .setTitle("مصروف جديد")
                .setView(layout)
                .setPositiveButton("حفظ", (dialog, which) -> {
                    String title = etTitle.getText().toString().trim();
                    String amountStr = etAmount.getText().toString().trim();
                    if (title.isEmpty() || amountStr.isEmpty()) {
                        Toast.makeText(this, "يرجى تعبئة جميع الحقول", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int selectedPos = spinner.getSelectedItemPosition();
                    int categoryId = currentCategories.get(selectedPos).id;
                    double amount = Double.parseDouble(amountStr);
                    long now = System.currentTimeMillis();

                    ExpenseDatabase.databaseWriteExecutor.execute(() ->
                            db.expenseDao().insert(new Expense(categoryId, title, amount, now))
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}