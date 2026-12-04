package com.mealbazar.app

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Member(val id: String, val name: String)

data class MealEntry(val date: String, val memberId: String, val count: Int)

data class Expense(
    val id: String,
    val date: String,
    val item: String,
    val amount: Double,
    val memberId: String
)

/** Reads and writes everything to SharedPreferences as JSON strings. */
class Store(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("meal_bazar", Context.MODE_PRIVATE)

    fun loadMembers(): List<Member> = readArray("members") {
        Member(it.getString("id"), it.getString("name"))
    }

    fun loadMeals(): List<MealEntry> = readArray("meals") {
        MealEntry(it.getString("date"), it.getString("memberId"), it.getInt("count"))
    }

    fun loadExpenses(): List<Expense> = readArray("expenses") {
        Expense(
            it.getString("id"),
            it.getString("date"),
            it.getString("item"),
            it.getDouble("amount"),
            it.getString("memberId")
        )
    }

    fun saveMembers(list: List<Member>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name)) }
        prefs.edit().putString("members", arr.toString()).apply()
    }

    fun saveMeals(list: List<MealEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("date", it.date)
                    .put("memberId", it.memberId)
                    .put("count", it.count)
            )
        }
        prefs.edit().putString("meals", arr.toString()).apply()
    }

    fun saveExpenses(list: List<Expense>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("date", it.date)
                    .put("item", it.item)
                    .put("amount", it.amount)
                    .put("memberId", it.memberId)
            )
        }
        prefs.edit().putString("expenses", arr.toString()).apply()
    }

    private fun <T> readArray(key: String, parse: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

/** Observable app data. Every change is saved immediately. Dates use ISO format (yyyy-MM-dd). */
class MessState(private val store: Store) {

    val members = mutableStateListOf<Member>()
    val meals = mutableStateListOf<MealEntry>()
    val expenses = mutableStateListOf<Expense>()

    init {
        members.addAll(store.loadMembers())
        meals.addAll(store.loadMeals())
        expenses.addAll(store.loadExpenses())
    }

    /** Returns false if the name is blank or already used. */
    fun addMember(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        if (members.any { it.name.equals(clean, ignoreCase = true) }) return false
        members.add(Member(UUID.randomUUID().toString(), clean))
        store.saveMembers(members)
        return true
    }

    /** Removing a member also deletes their meals and expenses. */
    fun removeMember(id: String) {
        members.removeAll { it.id == id }
        meals.removeAll { it.memberId == id }
        expenses.removeAll { it.memberId == id }
        store.saveMembers(members)
        store.saveMeals(meals)
        store.saveExpenses(expenses)
    }

    fun memberName(id: String): String = members.firstOrNull { it.id == id }?.name ?: "Unknown"

    fun mealCount(date: String, memberId: String): Int =
        meals.firstOrNull { it.date == date && it.memberId == memberId }?.count ?: 0

    fun setMeal(date: String, memberId: String, count: Int) {
        val index = meals.indexOfFirst { it.date == date && it.memberId == memberId }
        val safe = if (count < 0) 0 else count
        if (safe == 0) {
            if (index >= 0) meals.removeAt(index)
        } else if (index >= 0) {
            meals[index] = meals[index].copy(count = safe)
        } else {
            meals.add(MealEntry(date, memberId, safe))
        }
        store.saveMeals(meals)
    }

    fun addExpense(item: String, amount: Double, memberId: String, date: String) {
        expenses.add(Expense(UUID.randomUUID().toString(), date, item, amount, memberId))
        store.saveExpenses(expenses)
    }

    fun removeExpense(id: String) {
        expenses.removeAll { it.id == id }
        store.saveExpenses(expenses)
    }
}
