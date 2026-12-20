package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ArenaRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google ile giriş yapılmalıdır.")
    }

    // --- Quizzes ---

    fun observeQuizzes(expectedUid: String): Flow<List<QuizPack>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/quizzes"
        emitAll(
            db.collection("users").document(uid).collection("quizzes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        QuizPack::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveQuiz(
        quiz: QuizDocument,
        rawJson: String,
        source: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quizzes"
        return try {
            val uid = requireUserId()
            val safeTitle = quiz.title.trim().ifEmpty { "İsimsiz Test" }.take(120)
            val safeCategory = quiz.category.trim().ifEmpty { "Genel" }.take(60)
            val safeDifficulty = if (quiz.difficulty in listOf("kolay", "orta", "zor")) quiz.difficulty else "orta"
            val safeSource = if (source in listOf("gemini", "import", "builtin")) source else "import"
            require(rawJson.length in 2..200000) { "JSON boyutu geçerli sınırların dışında." }
            require(quiz.questions.size in 1..200) { "Soru sayısı 1 ile 200 arasında olmalıdır." }

            val docRef = db.collection("users").document(uid).collection("quizzes").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "category" to safeCategory,
                "difficulty" to safeDifficulty,
                "rawJson" to rawJson,
                "questionCount" to quiz.questions.size.toLong(),
                "timePerQuestion" to quiz.timePerQuestion.coerceIn(5, 120).toLong(),
                "source" to safeSource,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuiz(quizId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quizzes/$quizId"
        return try {
            val uid = requireUserId()
            require(quizId.isNotBlank()) { "Test ID boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("quizzes").document(quizId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Students ---

    fun observeStudents(expectedUid: String): Flow<List<Student>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/students"
        emitAll(
            db.collection("users").document(uid).collection("students")
                .orderBy("name", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Student::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addStudent(name: String, classGroup: String, avatarColor: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(80)
            require(safeName.isNotEmpty()) { "Öğrenci adı boş olamaz." }
            val safeGroup = classGroup.trim().take(40)
            val safeColor = avatarColor.trim().ifEmpty { "cyan" }.take(16)

            val docRef = db.collection("users").document(uid).collection("students").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "classGroup" to safeGroup,
                "avatarColor" to safeColor,
                "callCount" to 0L,
                "totalScore" to 0L,
                "bestScore" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addStudentsBulk(names: List<String>, classGroup: String): Result<Int> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students"
        return try {
            val uid = requireUserId()
            val colors = listOf("cyan", "coral", "amber", "mint", "violet", "rose", "teal", "orange")
            val cleaned = names.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(60)
            require(cleaned.isNotEmpty()) { "Eklenecek geçerli isim bulunamadı." }
            val safeGroup = classGroup.trim().take(40)
            val colRef = db.collection("users").document(uid).collection("students")
            path = colRef.path
            val batch = db.batch()
            cleaned.forEachIndexed { idx, name ->
                val docRef = colRef.document()
                val payload = mapOf(
                    "userId" to uid,
                    "name" to name,
                    "classGroup" to safeGroup,
                    "avatarColor" to colors[idx % colors.size],
                    "callCount" to 0L,
                    "totalScore" to 0L,
                    "bestScore" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(cleaned.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementStudentCall(student: Student): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/${student.id}"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Öğrenci ID boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("students").document(student.id)
            docPath = docRef.path
            val newCalls = (student.callCount + 1L).coerceAtMost(10000L)
            docRef.update(
                mapOf(
                    "callCount" to newCalls,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordStudentScore(student: Student, addedScore: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/${student.id}"
        return try {
            val uid = requireUserId()
            require(student.id.isNotBlank()) { "Öğrenci ID boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("students").document(student.id)
            docPath = docRef.path
            val safeAdded = addedScore.coerceAtLeast(0).toLong()
            val newTotal = (student.totalScore + safeAdded).coerceAtMost(1000000L)
            val newBest = maxOf(student.bestScore, safeAdded).coerceAtMost(1000000L)
            docRef.update(
                mapOf(
                    "totalScore" to newTotal,
                    "bestScore" to newBest,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/students/$studentId"
        return try {
            val uid = requireUserId()
            require(studentId.isNotBlank()) { "Öğrenci ID boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("students").document(studentId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Matches (Leaderboard / History) ---

    fun observeMatches(expectedUid: String): Flow<List<MatchRecord>> = flow {
        val uid = expectedUid.ifBlank { requireUserId() }
        val path = "users/$uid/matches"
        emitAll(
            db.collection("users").document(uid).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MatchRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveMatch(
        quizTitle: String,
        studentName: String,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        livesRemaining: Int,
        maxStreak: Int,
        mode: ArenaMode,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches"
        return try {
            val cleanStudentName = studentName.trim()
            val normalizedName = cleanStudentName.lowercase()
            if (cleanStudentName.isBlank() ||
                normalizedName == "öğrenci" ||
                normalizedName == "ogrenci" ||
                normalizedName == "öğrenciler" ||
                normalizedName == "ogrenciler" ||
                normalizedName == "yarışmacı" ||
                normalizedName == "yarismaci"
            ) {
                return Result.failure(IllegalArgumentException("Geçerli bir öğrenci veya sınıf adı gerekli."))
            }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("matches").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "quizTitle" to quizTitle.trim().ifEmpty { "Test" }.take(120),
                "studentName" to cleanStudentName.take(80),
                "score" to score.coerceIn(0, 1000000).toLong(),
                "correctCount" to correctCount.coerceIn(0, 500).toLong(),
                "totalQuestions" to totalQuestions.coerceIn(1, 500).toLong(),
                "livesRemaining" to livesRemaining.coerceIn(0, 3).toLong(),
                "maxStreak" to maxStreak.coerceIn(0, 500).toLong(),
                "mode" to mode.key,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
