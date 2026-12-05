package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.FamilyGroup
import com.example.data.model.GharConstants
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.UserSettings
import com.example.data.model.generateFamilyCode
import com.example.data.model.generateTransferId
import com.example.data.model.generateTxnId
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GharKhataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun settingsDoc(userId: String) =
        db.collection("users").document(userId).collection("settings").document("prefs")

    private fun membersCollection(userId: String, familyCode: String?): CollectionReference =
        if (!familyCode.isNullOrBlank()) {
            db.collection("families").document(familyCode).collection("members")
        } else {
            db.collection("users").document(userId).collection("members")
        }

    private fun transactionsCollection(userId: String, familyCode: String?): CollectionReference =
        if (!familyCode.isNullOrBlank()) {
            db.collection("families").document(familyCode).collection("transactions")
        } else {
            db.collection("users").document(userId).collection("transactions")
        }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun observeSettings(userId: String): Flow<UserSettings> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = settingsDoc(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserSettings(id = "prefs", userId = uid)
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMembers(userId: String, familyCode: String?): Flow<List<LedgerMember>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val col = membersCollection(uid, familyCode)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, col.path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String, familyCode: String?): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val col = transactionsCollection(uid, familyCode)
        emitAll(
            col.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, col.path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialUserSetup(userId: String): Result<Unit> {
        var path = "users/$userId/settings/prefs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val prefsRef = settingsDoc(uid)
            val prefsSnap = prefsRef.get().await()
            if (!prefsSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "currency" to "₹",
                    "darkMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                prefsRef.set(payload).await()
            }

            val membersCol = membersCollection(uid, null)
            path = membersCol.path
            val membersSnap = membersCol.limit(1).get().await()
            if (membersSnap.isEmpty) {
                val batch = db.batch()
                GharConstants.DEFAULT_MEMBER_NAMES.forEachIndexed { idx, name ->
                    val docRef = membersCol.document("m${idx + 1}")
                    batch.set(
                        docRef,
                        mapOf(
                            "ownerId" to uid,
                            "name" to name,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDarkMode(darkMode: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = settingsDoc(uid)
        return try {
            docRef.update(
                mapOf(
                    "darkMode" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCurrency(currency: String, familyCode: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = settingsDoc(uid)
        return try {
            require(currency in listOf("₹", "$", "€", "£")) { "Unsupported currency" }
            docRef.update(
                mapOf(
                    "currency" to currency,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!familyCode.isNullOrBlank()) {
                db.collection("families").document(familyCode)
                    .update(
                        mapOf(
                            "currency" to currency,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(
        familyCode: String?,
        existingId: String?,
        existingTxns: List<LedgerTransaction>,
        date: String,
        time: String,
        member: String,
        type: String,
        category: String,
        mode: String,
        amount: Double,
        notes: String
    ): Result<String> {
        var path = "transactions"
        return try {
            val uid = requireUserId()
            require(date.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date format" }
            require(time.matches(Regex("^\\d{2}:\\d{2}$"))) { "Invalid time format" }
            require(member.trim().length in 1..60) { "Invalid member name" }
            require(type == "Income" || type == "Expense") { "Invalid type" }
            require(category.trim().length in 1..60) { "Invalid category" }
            require(mode in listOf("Cash", "UPI", "Transfer")) { "Invalid mode" }
            require(amount > 0.0) { "Amount must be greater than 0" }
            val cleanNotes = notes.trim().take(500)

            val col = transactionsCollection(uid, familyCode)
            if (!existingId.isNullOrBlank()) {
                val docRef = col.document(existingId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "date" to date,
                        "time" to time,
                        "member" to member.trim(),
                        "type" to type,
                        "category" to category.trim(),
                        "mode" to mode,
                        "amount" to amount,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(existingId)
            } else {
                val newId = generateTxnId(date, existingTxns)
                val docRef = col.document(newId)
                path = docRef.path
                val payload = mapOf(
                    "ownerId" to uid,
                    "date" to date,
                    "time" to time,
                    "member" to member.trim(),
                    "type" to type,
                    "category" to category.trim(),
                    "mode" to mode,
                    "amount" to amount,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(newId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTransfer(
        familyCode: String?,
        existingTxns: List<LedgerTransaction>,
        date: String,
        time: String,
        fromMember: String,
        toMember: String,
        category: String,
        amount: Double,
        reason: String
    ): Result<String> {
        var path = "transactions"
        return try {
            val uid = requireUserId()
            require(date.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date" }
            require(time.matches(Regex("^\\d{2}:\\d{2}$"))) { "Invalid time" }
            require(fromMember.isNotBlank() && toMember.isNotBlank() && fromMember != toMember) {
                "Sender and receiver must be different"
            }
            require(amount > 0.0) { "Amount must be greater than 0" }
            val cleanCategory = category.ifBlank { "Transfer" }.take(60)
            val cleanReason = reason.trim().ifBlank { "Transfer" }.take(500)

            val transferId = generateTransferId(date, existingTxns)
            val outId = generateTxnId(date, existingTxns)
            val placeholderList = existingTxns + LedgerTransaction(id = outId, date = date)
            val inId = generateTxnId(date, placeholderList)

            val col = transactionsCollection(uid, familyCode)
            path = col.path
            val batch = db.batch()

            val outPayload = mapOf(
                "ownerId" to uid,
                "date" to date,
                "time" to time,
                "member" to fromMember,
                "type" to "Expense",
                "category" to cleanCategory,
                "mode" to "Transfer",
                "amount" to amount,
                "notes" to cleanReason,
                "transferId" to transferId,
                "transferPeer" to toMember,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val inPayload = mapOf(
                "ownerId" to uid,
                "date" to date,
                "time" to time,
                "member" to toMember,
                "type" to "Income",
                "category" to cleanCategory,
                "mode" to "Transfer",
                "amount" to amount,
                "notes" to cleanReason,
                "transferId" to transferId,
                "transferPeer" to fromMember,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            batch.set(col.document(outId), outPayload)
            batch.set(col.document(inId), inPayload)
            batch.commit().await()
            Result.success(transferId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(
        familyCode: String?,
        txn: LedgerTransaction,
        allTxns: List<LedgerTransaction>
    ): Result<Unit> {
        var path = "transactions/${txn.id}"
        return try {
            val uid = requireUserId()
            val col = transactionsCollection(uid, familyCode)
            path = col.path
            val targets = if (!txn.transferId.isNullOrBlank()) {
                allTxns.filter { it.transferId == txn.transferId }.ifEmpty { listOf(txn) }
            } else {
                listOf(txn)
            }
            val batch = db.batch()
            targets.forEach { target ->
                batch.delete(col.document(target.id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMember(
        familyCode: String?,
        existingMember: LedgerMember?,
        newName: String,
        newAvatarData: String?,
        avatarChanged: Boolean,
        allMembers: List<LedgerMember>,
        allTxns: List<LedgerTransaction>
    ): Result<LedgerMember> {
        var path = "members"
        return try {
            val uid = requireUserId()
            val cleanName = newName.trim()
            require(cleanName.length in 1..60) { "Please enter a valid name (1-60 chars)" }

            val col = membersCollection(uid, familyCode)
            val txnsCol = transactionsCollection(uid, familyCode)

            if (existingMember != null) {
                if (cleanName != existingMember.name && allMembers.any { it.name == cleanName }) {
                    return Result.failure(IllegalArgumentException("That name is already used by another member"))
                }
                val docRef = col.document(existingMember.id)
                path = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (avatarChanged) {
                    if (newAvatarData != null) {
                        require(newAvatarData.length <= 150_000) { "Avatar image too large" }
                        updates["avatarData"] = newAvatarData
                    } else {
                        updates["avatarData"] = FieldValue.delete()
                    }
                }
                docRef.update(updates).await()

                if (cleanName != existingMember.name) {
                    val toRename = allTxns.filter { it.member == existingMember.name }
                    toRename.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { t ->
                            batch.update(
                                txnsCol.document(t.id),
                                mapOf(
                                    "member" to cleanName,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        batch.commit().await()
                    }
                }
                val finalAvatar = if (avatarChanged) newAvatarData else existingMember.avatarData
                Result.success(existingMember.copy(name = cleanName, avatarData = finalAvatar))
            } else {
                if (allMembers.any { it.name == cleanName }) {
                    return Result.failure(IllegalArgumentException("A member with that name already exists"))
                }
                val newId = "m${System.currentTimeMillis()}"
                val docRef = col.document(newId)
                path = docRef.path
                val payload = mutableMapOf<String, Any?>(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "active" to true,
                    "avatarData" to newAvatarData?.takeIf { it.isNotBlank() && it.length <= 150_000 },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                Result.success(
                    LedgerMember(
                        id = newId,
                        ownerId = uid,
                        name = cleanName,
                        active = true,
                        avatarData = newAvatarData
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(familyCode: String?, member: LedgerMember): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = membersCollection(uid, familyCode).document(member.id)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createFamilyCode(
        currentCurrency: String,
        currentMembers: List<LedgerMember>,
        currentTxns: List<LedgerTransaction>
    ): Result<String> {
        var path = "families"
        return try {
            val uid = requireUserId()
            var code = generateFamilyCode()
            var attempts = 0
            while (attempts < 5) {
                val snap = db.collection("families").document(code).get().await()
                if (!snap.exists()) break
                code = generateFamilyCode()
                attempts++
            }
            val familyRef = db.collection("families").document(code)
            path = familyRef.path
            familyRef.set(
                mapOf(
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "currency" to currentCurrency,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val famMembersCol = familyRef.collection("members")
            val famTxnsCol = familyRef.collection("transactions")

            val membersToCopy = currentMembers.ifEmpty {
                GharConstants.DEFAULT_MEMBER_NAMES.mapIndexed { idx, name ->
                    LedgerMember(id = "m${idx + 1}", ownerId = uid, name = name, active = true)
                }
            }
            membersToCopy.chunked(300).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { m ->
                    val mPayload = mapOf<String, Any?>(
                        "ownerId" to uid,
                        "name" to m.name,
                        "active" to m.active,
                        "avatarData" to m.avatarData?.takeIf { it.isNotBlank() && it.length <= 150_000 },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    batch.set(famMembersCol.document(m.id.ifBlank { "m_${System.nanoTime()}" }), mPayload)
                }
                batch.commit().await()
            }

            currentTxns.chunked(300).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { t ->
                    val tPayload = mapOf<String, Any?>(
                        "ownerId" to uid,
                        "date" to t.date,
                        "time" to t.time,
                        "member" to t.member,
                        "type" to t.type,
                        "category" to t.category,
                        "mode" to t.mode,
                        "amount" to t.amount,
                        "notes" to t.notes.take(500),
                        "transferId" to t.transferId?.takeIf { it.isNotBlank() },
                        "transferPeer" to t.transferPeer?.takeIf { it.isNotBlank() },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    batch.set(famTxnsCol.document(t.id), tPayload)
                }
                batch.commit().await()
            }

            settingsDoc(uid).update(
                mapOf(
                    "familyCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinFamilyCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Family code must be 6 letters/numbers"))
        }
        val familyRef = db.collection("families").document(code)
        return try {
            val uid = requireUserId()
            val snap = familyRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No family found with code $code"))
            }
            val group = snap.toObject(FamilyGroup::class.java)
                ?: return Result.failure(IllegalStateException("Invalid family group"))

            if (uid !in group.memberUids) {
                val updatedList = group.memberUids + uid
                familyRef.update(
                    mapOf(
                        "memberUids" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            settingsDoc(uid).update(
                mapOf(
                    "familyCode" to code,
                    "currency" to group.currency.ifBlank { "₹" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, familyRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveFamilySync(currentFamilyCode: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val prefsRef = settingsDoc(uid)
        return try {
            if (!currentFamilyCode.isNullOrBlank()) {
                val familyRef = db.collection("families").document(currentFamilyCode)
                val snap = familyRef.get().await()
                val group = snap.toObject(FamilyGroup::class.java)
                if (group != null && uid in group.memberUids && group.memberUids.size > 1) {
                    familyRef.update(
                        mapOf(
                            "memberUids" to group.memberUids.filterNot { it == uid },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            prefsRef.update(
                mapOf(
                    "familyCode" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, prefsRef.path)
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(
        familyCode: String?,
        members: List<LedgerMember>,
        transactions: List<LedgerTransaction>,
        currency: String,
        darkMode: Boolean
    ): Result<Unit> {
        var path = "restore"
        return try {
            val uid = requireUserId()
            val membersCol = membersCollection(uid, familyCode)
            val txnsCol = transactionsCollection(uid, familyCode)

            path = membersCol.path
            members.chunked(300).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { m ->
                    val docId = m.id.ifBlank { "m_${System.nanoTime()}" }
                        .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    val payload = mapOf<String, Any?>(
                        "ownerId" to uid,
                        "name" to m.name.take(60),
                        "active" to m.active,
                        "avatarData" to m.avatarData?.takeIf { it.isNotBlank() && it.length <= 150_000 },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    batch.set(membersCol.document(docId), payload)
                }
                batch.commit().await()
            }

            path = txnsCol.path
            transactions.chunked(300).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { t ->
                    if (t.amount > 0.0 && t.date.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                        val docId = t.id.ifBlank { "TXN-${System.nanoTime()}" }
                            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                        val safeTime = if (t.time.matches(Regex("^\\d{2}:\\d{2}$"))) t.time else "12:00"
                        val safeType = if (t.type == "Income" || t.type == "Expense") t.type else "Expense"
                        val safeMode = if (t.mode in listOf("Cash", "UPI", "Transfer")) t.mode else "Cash"
                        val payload = mapOf<String, Any?>(
                            "ownerId" to uid,
                            "date" to t.date,
                            "time" to safeTime,
                            "member" to t.member.ifBlank { "Other" }.take(60),
                            "type" to safeType,
                            "category" to t.category.ifBlank { "Other" }.take(60),
                            "mode" to safeMode,
                            "amount" to t.amount,
                            "notes" to t.notes.take(500),
                            "transferId" to t.transferId?.takeIf { it.isNotBlank() },
                            "transferPeer" to t.transferPeer?.takeIf { it.isNotBlank() },
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ).filterValues { it != null } as Map<String, Any>
                        batch.set(txnsCol.document(docId), payload)
                    }
                }
                batch.commit().await()
            }

            val safeCurrency = if (currency in listOf("₹", "$", "€", "£")) currency else "₹"
            settingsDoc(uid).update(
                mapOf(
                    "currency" to safeCurrency,
                    "darkMode" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
