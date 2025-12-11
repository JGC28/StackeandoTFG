package com.example.stackeandotfg.data

import com.example.stackeandotfg.data.model.Product
import com.example.stackeandotfg.data.model.RecipeIngredient
import com.example.stackeandotfg.data.model.ShoppingList
import com.example.stackeandotfg.data.model.ShoppingListItem
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.concurrent.TimeUnit

class ShoppingRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userDoc() =
        auth.currentUser?.uid?.let { uid ->
            db.collection("users").document(uid)
        } ?: throw IllegalStateException("Usuario no autenticado")

    // ===================== DESPENSA (PRODUCTS) ======================

    suspend fun getProducts(): List<Product> {
        val snapshot = userDoc()
            .collection("products")
            .get()
            .await()

        return snapshot.documents.map { doc ->
            Product(
                id = doc.id,
                name = doc.getString("name") ?: "",
                quantity = doc.getDouble("quantity") ?: 0.0,
                unit = doc.getString("unit") ?: "uds",
                category = doc.getString("category"),
                barcode = doc.getString("barcode"),
                isPinned = doc.getBoolean("isPinned") ?: false,
                nextSuggested = doc.getTimestamp("nextSuggested"),
                timesBought = (doc.getLong("timesBought") ?: 0L).toInt(),
                price = doc.getDouble("price"),
                purchaseDate = doc.getTimestamp("purchaseDate"),
                expiryDate = doc.getTimestamp("expiryDate"),
                photoUrl = doc.getString("photoUrl")
            )
        }
    }

    suspend fun upsertProduct(product: Product) {
        val baseDoc = userDoc().collection("products")

        val docRef = if (product.id.isBlank()) {
            if (!product.barcode.isNullOrBlank()) baseDoc.document(product.barcode!!)
            else baseDoc.document()
        } else {
            baseDoc.document(product.id)
        }

        val data = hashMapOf(
            "name" to product.name,
            "quantity" to product.quantity,
            "unit" to product.unit,
            "category" to product.category,
            "barcode" to product.barcode,
            "isPinned" to product.isPinned,
            "nextSuggested" to product.nextSuggested,
            "timesBought" to product.timesBought,
            "price" to product.price,
            "purchaseDate" to product.purchaseDate,
            "expiryDate" to product.expiryDate,
            "photoUrl" to product.photoUrl
        )

        docRef.set(data).await()
    }

    suspend fun setFavorite(productId: String, pinned: Boolean) {
        userDoc()
            .collection("products")
            .document(productId)
            .update("isPinned", pinned)
            .await()
    }

    suspend fun deleteProduct(productId: String) {
        userDoc()
            .collection("products")
            .document(productId)
            .delete()
            .await()
    }

    suspend fun addPurchase(productId: String, amount: Double) {
        val userDoc = userDoc()
        val productRef = userDoc.collection("products").document(productId)
        val purchasesCol = productRef.collection("purchases")

        val now = Timestamp.now()

        val purchaseData = hashMapOf(
            "productId" to productId,
            "amount" to amount,
            "date" to now
        )

        purchasesCol.add(purchaseData).await()
        productRef.update("timesBought", FieldValue.increment(1)).await()

        val purchasesSnap = purchasesCol
            .orderBy("date")
            .get()
            .await()

        val dates: List<Date> = purchasesSnap.documents
            .mapNotNull { it.getTimestamp("date")?.toDate() }

        if (dates.isEmpty()) return

        val nextSuggested = calculateNextSuggestedDate(dates)
        productRef.update("nextSuggested", nextSuggested).await()
    }

    private fun calculateNextSuggestedDate(dates: List<Date>): Timestamp {
        if (dates.size == 1) {
            val base = dates.last()
            val nextMillis = base.time + TimeUnit.DAYS.toMillis(7)
            return Timestamp(Date(nextMillis))
        }

        val intervalsDays = dates.zipWithNext().map { (prev, next) ->
            val diffMillis = next.time - prev.time
            (diffMillis / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(1)
        }

        val avgDays = intervalsDays.average().coerceAtLeast(1.0)
        val base = dates.last()
        val nextMillis = base.time + TimeUnit.DAYS.toMillis(avgDays.toLong())

        return Timestamp(Date(nextMillis))
    }

    // ===================== LISTAS DE LA COMPRA ======================

    private fun shoppingListsCollection() = userDoc().collection("shoppingLists")
    private fun shoppingListItemsCollection() = userDoc().collection("shoppingListItems")

    private suspend fun requireListOpen(listId: String) {
        val doc = shoppingListsCollection().document(listId).get().await()
        if (!doc.exists()) throw IllegalStateException("La lista no existe.")
        val closed = doc.getBoolean("isClosed") ?: false
        if (closed) throw IllegalStateException("La lista está cerrada. No se pueden añadir productos.")
    }

    // ✅ Create con foto opcional
    suspend fun createShoppingList(name: String, photoUrl: String? = null): ShoppingList {
        val docRef = shoppingListsCollection().document()

        val data = hashMapOf(
            "name" to name,
            "createdAt" to Timestamp.now(),
            "isFavorite" to false,
            "isClosed" to false,
            "totalPrice" to null,
            "photoUrl" to photoUrl
        )

        docRef.set(data).await()

        return ShoppingList(
            id = docRef.id,
            name = name,
            createdAt = data["createdAt"] as Timestamp,
            isFavorite = false,
            isClosed = false,
            totalPrice = null,
            photoUrl = photoUrl
        )
    }

    // ✅ Editar foto lista
    suspend fun updateShoppingListPhoto(listId: String, photoUrl: String?) {
        shoppingListsCollection()
            .document(listId)
            .update("photoUrl", photoUrl)
            .await()
    }

    suspend fun getShoppingLists(): List<ShoppingList> {
        val snap = shoppingListsCollection()
            .orderBy("createdAt")
            .get()
            .await()

        return snap.documents.map { doc ->
            ShoppingList(
                id = doc.id,
                name = doc.getString("name") ?: "",
                createdAt = doc.getTimestamp("createdAt") ?: Timestamp.now(),
                isFavorite = doc.getBoolean("isFavorite") ?: false,
                isClosed = doc.getBoolean("isClosed") ?: false,
                totalPrice = doc.getDouble("totalPrice"),
                photoUrl = doc.getString("photoUrl")
            )
        }
    }

    suspend fun getOpenShoppingLists(): List<ShoppingList> =
        getShoppingLists().filter { !it.isClosed }

    suspend fun deleteShoppingList(listId: String) {
        shoppingListsCollection().document(listId).delete().await()

        val itemsSnap = shoppingListItemsCollection()
            .whereEqualTo("listId", listId)
            .get()
            .await()

        for (doc in itemsSnap.documents) {
            doc.reference.delete().await()
        }
    }

    suspend fun setShoppingListFavorite(listId: String, favorite: Boolean) {
        shoppingListsCollection()
            .document(listId)
            .update("isFavorite", favorite)
            .await()
    }

    suspend fun closeShoppingList(listId: String, totalPrice: Double) {
        shoppingListsCollection()
            .document(listId)
            .update(
                mapOf(
                    "isClosed" to true,
                    "totalPrice" to totalPrice
                )
            )
            .await()
    }

    suspend fun getShoppingListItems(listId: String): List<ShoppingListItem> {
        val snap = shoppingListItemsCollection()
            .whereEqualTo("listId", listId)
            .get()
            .await()

        return snap.documents.map { doc ->
            ShoppingListItem(
                id = doc.id,
                listId = doc.getString("listId") ?: "",
                name = doc.getString("name") ?: "",
                quantity = doc.getDouble("quantity") ?: 1.0,
                unit = doc.getString("unit") ?: "uds",
                notes = doc.getString("notes"),
                photoUrl = doc.getString("photoUrl"),
                barcode = doc.getString("barcode"),
                checked = doc.getBoolean("checked") ?: false
            )
        }
    }

    suspend fun upsertShoppingListItem(item: ShoppingListItem) {
        requireListOpen(item.listId)

        val base = shoppingListItemsCollection()
        val docRef = if (item.id.isBlank()) base.document() else base.document(item.id)

        val data = hashMapOf(
            "listId" to item.listId,
            "name" to item.name,
            "quantity" to item.quantity,
            "unit" to item.unit,
            "notes" to item.notes,
            "photoUrl" to item.photoUrl,
            "barcode" to item.barcode,
            "checked" to item.checked
        )

        docRef.set(data).await()
    }

    suspend fun toggleShoppingListItemChecked(itemId: String, checked: Boolean) {
        shoppingListItemsCollection()
            .document(itemId)
            .update("checked", checked)
            .await()
    }

    suspend fun deleteShoppingListItem(itemId: String) {
        shoppingListItemsCollection()
            .document(itemId)
            .delete()
            .await()
    }

    // ===================== PUENTE DESPENSA -> LISTA ======================

    suspend fun addShoppingItemFromProduct(product: Product, amount: Double = 1.0) {
        val lists = getShoppingLists()
        val target = lists.firstOrNull { !it.isClosed } ?: createShoppingList("General")

        val item = ShoppingListItem(
            listId = target.id,
            name = product.name,
            quantity = amount,
            unit = product.unit.ifBlank { "uds" },
            photoUrl = product.photoUrl,
            barcode = product.barcode,
            checked = false
        )

        upsertShoppingListItem(item)
    }

    suspend fun addShoppingItemFromProductToList(
        product: Product,
        listId: String,
        amount: Double = 1.0
    ) {
        requireListOpen(listId)

        val item = ShoppingListItem(
            listId = listId,
            name = product.name,
            quantity = amount,
            unit = product.unit.ifBlank { "uds" },
            photoUrl = product.photoUrl,
            barcode = product.barcode,
            checked = false
        )

        upsertShoppingListItem(item)
    }

    // ===================== INGREDIENTE -> LISTA ======================

    suspend fun addShoppingItemFromIngredientToList(
        ingredient: RecipeIngredient,
        listId: String
    ) {
        requireListOpen(listId)

        val item = ShoppingListItem(
            listId = listId,
            name = ingredient.name,
            quantity = ingredient.quantity.takeIf { it > 0 } ?: 1.0,
            unit = ingredient.unit.ifBlank { "uds" },
            photoUrl = ingredient.imageUrl,
            barcode = ingredient.barcode,
            checked = false
        )

        upsertShoppingListItem(item)
    }

    // ===================== LISTA -> DESPENSA ======================

    suspend fun addProductFromShoppingListItem(item: ShoppingListItem) {
        val product = Product(
            id = "",
            name = item.name,
            quantity = item.quantity.takeIf { it > 0 } ?: 1.0,
            unit = item.unit.ifBlank { "uds" },
            category = null,
            barcode = item.barcode,
            isPinned = false,
            nextSuggested = null,
            timesBought = 0,
            price = null,
            purchaseDate = null,
            expiryDate = null,
            photoUrl = item.photoUrl
        )

        upsertProduct(product)
    }
}

