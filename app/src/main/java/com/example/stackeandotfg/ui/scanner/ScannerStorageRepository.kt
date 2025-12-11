package com.example.stackeandotfg.ui.scanner

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Repositorio del escáner 100% compatible con tu ShoppingRepository.
 *
 * Rutas reales usadas por tu app:
 * - /users/{uid}/products
 * - /users/{uid}/shoppingLists
 * - /users/{uid}/shoppingListItems
 *
 * ✅ Esto garantiza que lo que añades desde el escáner
 *     aparece en tu interfaz de Listas.
 */
class ScannerStorageRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    companion object {
        private const val COL_USERS = "users"
        private const val COL_PRODUCTS = "products"
        private const val COL_SHOPPING_LISTS = "shoppingLists"
        private const val COL_SHOPPING_LIST_ITEMS = "shoppingListItems"
    }

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Usuario no autenticado")

    private fun userDoc(uid: String) =
        db.collection(COL_USERS).document(uid)

    private fun userProducts(uid: String) =
        userDoc(uid).collection(COL_PRODUCTS)

    private fun userLists(uid: String) =
        userDoc(uid).collection(COL_SHOPPING_LISTS)

    private fun userListItems(uid: String) =
        userDoc(uid).collection(COL_SHOPPING_LIST_ITEMS)

    suspend fun getListsLite(): List<ShoppingListLite> {
        val uid = requireUid()
        val snap = userLists(uid).get().await()

        return snap.documents.mapNotNull { d ->
            val name = d.getString("name")
            if (name.isNullOrBlank()) return@mapNotNull null
            ShoppingListLite(id = d.id, name = name)
        }.sortedBy { it.name.lowercase() }
    }

    /**
     * Guardar en despensa.
     *
     * ✅ Tu Product en repo usa quantity Double.
     * ✅ Evitamos el error: "Field 'quantity' is not a java.lang.Number"
     */
    suspend fun addToPantry(info: OpenFoodProductInfo) {
        val uid = requireUid()
        val barcode = info.barcode ?: return
        val name = info.name ?: "Producto"

        val data = hashMapOf(
            "name" to name,
            "barcode" to barcode,
            "quantity" to 1.0,
            "unit" to "uds",
            "category" to null,
            "isPinned" to false,
            "nextSuggested" to null,
            "timesBought" to 0,
            "price" to null,
            "purchaseDate" to null,
            "expiryDate" to null,
            "photoUrl" to info.imageUrl
        )

        // Si quieres evitar duplicados por barcode:
        userProducts(uid).document(barcode).set(data).await()
    }

    /**
     * Guardar en lista de la compra.
     *
     * ✅ Escribe exactamente en:
     * /users/{uid}/shoppingListItems
     *
     * ✅ Con campos idénticos a los que
     * ShoppingRepository.getShoppingListItems() espera.
     */
    suspend fun addToList(listId: String, info: OpenFoodProductInfo) {
        val uid = requireUid()
        val barcode = info.barcode
        val name = info.name ?: "Producto"

        val data = hashMapOf(
            "listId" to listId,
            "name" to name,
            "quantity" to 1.0,
            "unit" to "uds",
            "notes" to null,
            "photoUrl" to info.imageUrl,
            "barcode" to barcode,
            "checked" to false
        )

        // ID automático -> tu repo lo maneja perfecto
        userListItems(uid).add(data).await()
    }
}

