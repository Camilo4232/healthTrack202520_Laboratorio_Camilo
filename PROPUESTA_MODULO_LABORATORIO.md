# PROPUESTA DE SOLUCIÓN - MÓDULO DE LABORATORIO
## HEALTH TRACK - Sistema Integral de Gestión de Pacientes y Servicios Médicos

**Proyecto Final 202520 - Ingeniería del Software III**
**Responsable:** ORTIZ GONZÁLEZ CAMILO ANDRES
**Fecha:** 24 de noviembre de 2025

---

## 1. DESCRIPCIÓN GENERAL DEL MÓDULO

### 1.1 Propósito
El módulo de LABORATORIO permite al usuario con rol de doctor registrar, consultar, actualizar e inactivar los resultados de exámenes de laboratorio realizados a pacientes dentro de su tratamiento médico. Este módulo es fundamental para mantener un historial clínico completo y documentado de las pruebas diagnósticas realizadas.

### 1.2 Alcance
- **Gestión completa de resultados de laboratorio** asociados a tratamientos médicos
- **Registro de recomendaciones clínicas** basadas en los resultados obtenidos
- **Consulta del historial completo** de laboratorios por paciente
- **Control de acceso** exclusivo para usuarios con rol de doctor
- **Validaciones de integridad** según estados de citas y emergencias

### 1.3 Usuario Principal
- **Doctor autenticado** con perfil activo en el sistema

---

## 2. MODELO DE DATOS

### 2.1 Entidades del Módulo

#### **LABORATORY_RESULT**
Almacena la información de los exámenes de laboratorio realizados a un paciente dentro de su tratamiento.

```sql
CREATE TABLE LABORATORY_RESULT (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_treatment_details INTEGER NOT NULL,
    value TEXT(50) NOT NULL,
    status TEXT(10) NOT NULL DEFAULT 'ACTIVE',

    FOREIGN KEY (id_treatment_details) REFERENCES TREATMENT_DETAILS(id),
    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);
```

**Campos:**
- `id`: Integer(10) - Identificador auto incremental
- `id_treatment_details`: Integer(10) - Referencia a TREATMENT_DETAILS (el registro debe corresponder a servicios parametrizados como laboratorio)
- `value`: Text(50) - Valor encontrado en el análisis (almacenado en MAYÚSCULAS)
- `status`: Text(10) - Estado del registro: ACTIVE, INACTIVE

**Reglas de Negocio:**
- El `value` DEBE almacenarse en mayúsculas sostenidas
- El `id_treatment_details` DEBE corresponder a un servicio con `laboratory = 'YES'`
- Estado por defecto: `ACTIVE`
- No se permite borrado físico, solo cambio de estado a `INACTIVE`

---

#### **LABORATORY_RECOMENDATION**
Almacena las recomendaciones del doctor frente al procedimiento y resultados de laboratorio.

```sql
CREATE TABLE LABORATORY_RECOMENDATION (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_laboratory_result INTEGER NOT NULL,
    recomendation TEXT(100) NOT NULL,

    FOREIGN KEY (id_laboratory_result) REFERENCES LABORATORY_RESULT(id)
);
```

**Campos:**
- `id`: Integer(10) - Identificador auto incremental
- `id_laboratory_result`: Integer(10) - Referencia a LABORATORY_RESULT
- `recomendation`: Text(100) - Recomendación registrada por el doctor (almacenada en MAYÚSCULAS)

**Reglas de Negocio:**
- La `recomendation` DEBE almacenarse en mayúsculas sostenidas
- Máximo 100 caracteres
- Puede haber múltiples recomendaciones para un mismo resultado
- Solo se pueden crear/editar si el estado del resultado es `ACTIVE`

---

### 2.2 Relaciones con Otras Entidades

```
TREATMENT_DETAILS ──(1:N)── LABORATORY_RESULT ──(1:N)── LABORATORY_RECOMENDATION
       │
       └── TREATMENT ──(1:1)── APPOINTMENT/EMERGENCY_PROCESS
                               │
                               └── PATIENT
```

**Dependencias Críticas:**
1. **TREATMENT_DETAILS** → Para identificar el servicio de laboratorio
2. **TREATMENT** → Para obtener información del tratamiento completo
3. **SERVICES_TYPE** → Para validar que `laboratory = 'YES'`
4. **APPOINTMENT** → Para validar estados de citas (PENDING, INPROGRESS, COMPLETED)
5. **EMERGENCY** → Para validar estados de emergencias (INPROGRESS, COMPLETED)
6. **PATIENT** → Para búsqueda y visualización de datos del paciente

---

## 3. REQUISITOS FUNCIONALES

### RF-LAB-01: Registrar Resultado de Laboratorio

**Descripción:**
Como doctor autenticado, QUIERO registrar los resultados de laboratorio correspondientes a un tratamiento válido, PARA dejar documentados los valores obtenidos durante la atención del paciente.

**Precondiciones:**
1. El usuario debe tener perfil de doctor activo
2. La cita o emergencia asociada NO debe estar en estado `COMPLETED`
3. El tratamiento seleccionado debe corresponder a un servicio clasificado como laboratorio (`laboratory = 'YES'`)

**Flujo Normal:**
1. El doctor busca al paciente por su documento de identidad
2. El sistema muestra las citas y emergencias del paciente en estados válidos:
   - **Citas:** PENDING, INPROGRESS
   - **Emergencias:** INPROGRESS
3. El doctor selecciona una cita o emergencia
4. El sistema lista los tratamientos y detalles asociados a servicios de laboratorio (`SERVICES_TYPE.laboratory = 'YES'`)
5. El doctor selecciona el detalle del tratamiento correspondiente
6. El doctor ingresa el valor del examen (texto libre, máx. 50 caracteres)
7. El sistema convierte automáticamente el valor a MAYÚSCULAS
8. El doctor confirma el registro
9. El sistema almacena el resultado con `status = 'ACTIVE'`
10. El sistema muestra mensaje de confirmación

**Postcondiciones:**
- Se registra un nuevo resultado de laboratorio en estado ACTIVE
- El resultado queda disponible para consulta y edición (mientras la atención no esté finalizada)

**Criterios de Aceptación:**
- ✓ No se permite registrar resultados si la atención está finalizada (estado COMPLETED)
- ✓ El valor del examen se almacena en MAYÚSCULAS automáticamente
- ✓ El valor no debe superar 50 caracteres
- ✓ El registro debe quedar asociado a un detalle de tratamiento válido de laboratorio
- ✓ Sistema muestra mensaje de confirmación al completar el registro
- ✓ Validar que el `id_treatment_details` corresponde a un servicio con `laboratory = 'YES'`

**Validaciones:**
```kotlin
fun validateLaboratoryRegistration(
    idTreatmentDetail: Int,
    value: String,
    appointmentStatus: String? = null,
    emergencyStatus: String? = null
): ValidationResult {
    // 1. Validar que el servicio sea de laboratorio
    val service = getServiceFromTreatmentDetail(idTreatmentDetail)
    if (service.laboratory != "YES") {
        return ValidationResult.error("El servicio seleccionado no es de laboratorio")
    }

    // 2. Validar estado de cita/emergencia
    if (appointmentStatus == "COMPLETED" || emergencyStatus == "COMPLETED") {
        return ValidationResult.error("No se pueden registrar resultados en atenciones finalizadas")
    }

    // 3. Validar longitud del valor
    if (value.length > 50) {
        return ValidationResult.error("El valor no puede superar 50 caracteres")
    }

    // 4. Validar que no esté vacío
    if (value.isBlank()) {
        return ValidationResult.error("Debe ingresar un valor para el resultado")
    }

    return ValidationResult.success()
}
```

---

### RF-LAB-02: Registrar Recomendación de Laboratorio

**Descripción:**
Como doctor, QUIERO registrar recomendaciones clínicas para un resultado de laboratorio, PARA complementar la interpretación del examen y orientar decisiones médicas.

**Precondiciones:**
1. El usuario debe tener perfil de doctor activo
2. Debe existir un resultado de laboratorio registrado en estado ACTIVE
3. La cita o emergencia asociada NO debe estar finalizada (estado diferente de COMPLETED)

**Flujo Normal:**
1. El doctor accede al historial de laboratorio del paciente
2. El sistema muestra los resultados de laboratorio existentes
3. El doctor selecciona un resultado de laboratorio
4. El doctor ingresa la recomendación clínica (texto libre, máx. 100 caracteres)
5. El sistema convierte automáticamente la recomendación a MAYÚSCULAS
6. El doctor confirma el registro
7. El sistema guarda la recomendación asociada al resultado

**Postcondiciones:**
- Se registra una nueva recomendación asociada al resultado de laboratorio
- La recomendación queda disponible para consulta

**Criterios de Aceptación:**
- ✓ No se permite registrar recomendaciones si la atención está finalizada
- ✓ La recomendación se almacena en MAYÚSCULAS automáticamente
- ✓ La recomendación no debe superar 100 caracteres
- ✓ Solo se pueden registrar recomendaciones sobre resultados existentes en estado ACTIVE
- ✓ Sistema muestra mensaje de confirmación
- ✓ Se permiten múltiples recomendaciones para un mismo resultado

**Validaciones:**
```kotlin
fun validateRecomendationRegistration(
    idLabResult: Int,
    recomendation: String,
    labResultStatus: String,
    appointmentStatus: String? = null,
    emergencyStatus: String? = null
): ValidationResult {
    // 1. Validar que el resultado exista y esté activo
    if (labResultStatus != "ACTIVE") {
        return ValidationResult.error("Solo se pueden agregar recomendaciones a resultados activos")
    }

    // 2. Validar estado de cita/emergencia
    if (appointmentStatus == "COMPLETED" || emergencyStatus == "COMPLETED") {
        return ValidationResult.error("No se pueden agregar recomendaciones en atenciones finalizadas")
    }

    // 3. Validar longitud
    if (recomendation.length > 100) {
        return ValidationResult.error("La recomendación no puede superar 100 caracteres")
    }

    // 4. Validar que no esté vacía
    if (recomendation.isBlank()) {
        return ValidationResult.error("Debe ingresar una recomendación")
    }

    return ValidationResult.success()
}
```

---

### RF-LAB-03: Consultar Historial de Laboratorio

**Descripción:**
Como doctor, QUIERO consultar los resultados de laboratorio y sus recomendaciones, PARA tener una visión completa de la historia clínica del paciente.

**Precondiciones:**
1. El usuario debe tener perfil de doctor autenticado
2. El paciente debe existir en el sistema

**Flujo Normal:**
1. El doctor busca al paciente por documento de identidad
2. El sistema muestra la información básica del paciente
3. El doctor accede a la sección de historial de laboratorio
4. El sistema lista todas las citas y emergencias del paciente que tengan tratamientos de laboratorio
5. El sistema muestra para cada resultado:
   - Fecha de la cita/emergencia
   - Tipo de servicio de laboratorio
   - Componente del tratamiento
   - Valor del resultado
   - Estado del resultado
   - Recomendaciones asociadas
6. El doctor puede filtrar por:
   - Rango de fechas
   - Estado del resultado (ACTIVE/INACTIVE)
   - Tipo de servicio
7. El sistema ordena los resultados por fecha descendente (más recientes primero)

**Postcondiciones:**
- El doctor visualiza el historial completo de laboratorios del paciente
- La información se presenta de forma clara y ordenada

**Criterios de Aceptación:**
- ✓ Se muestran TODOS los resultados (ACTIVE e INACTIVE) con indicación clara del estado
- ✓ Se incluyen las recomendaciones asociadas a cada resultado
- ✓ La información se ordena cronológicamente
- ✓ Se muestra información completa: servicio, componente, valor, fecha, doctor que registró
- ✓ Se permite filtrado por fecha, estado y tipo de servicio
- ✓ La interfaz es clara y de fácil lectura

---

### RF-LAB-04: Actualizar Resultado de Laboratorio

**Descripción:**
Como doctor, QUIERO modificar un resultado de laboratorio previamente registrado, PARA corregir errores o actualizar información cuando sea necesario.

**Precondiciones:**
1. El usuario debe tener perfil de doctor activo
2. El resultado de laboratorio debe existir y estar en estado ACTIVE
3. La cita o emergencia asociada NO debe estar en estado COMPLETED
4. Idealmente, solo el doctor que registró el resultado puede modificarlo (opcional, según política institucional)

**Flujo Normal:**
1. El doctor accede al historial de laboratorio del paciente
2. El sistema muestra los resultados editables (ACTIVE en atenciones no finalizadas)
3. El doctor selecciona el resultado a modificar
4. El sistema muestra el formulario con los datos actuales precargados
5. El doctor modifica el valor del resultado
6. El sistema convierte automáticamente a MAYÚSCULAS
7. El doctor confirma la actualización
8. El sistema actualiza el registro manteniendo el `id` original
9. El sistema muestra mensaje de confirmación

**Postcondiciones:**
- El resultado de laboratorio se actualiza con la nueva información
- Se mantiene el historial de auditoría (opcional: agregar campos de auditoría)

**Criterios de Aceptación:**
- ✓ Solo se pueden editar resultados en estado ACTIVE
- ✓ No se permite edición si la atención está finalizada (COMPLETED)
- ✓ El valor actualizado se almacena en MAYÚSCULAS
- ✓ Se mantiene la validación de 50 caracteres máximo
- ✓ Sistema muestra confirmación de actualización exitosa

**Validaciones:**
```kotlin
fun validateLaboratoryUpdate(
    labResultId: Int,
    newValue: String,
    currentStatus: String,
    appointmentStatus: String? = null,
    emergencyStatus: String? = null
): ValidationResult {
    // 1. Validar que el resultado esté activo
    if (currentStatus != "ACTIVE") {
        return ValidationResult.error("Solo se pueden editar resultados activos")
    }

    // 2. Validar estado de atención
    if (appointmentStatus == "COMPLETED" || emergencyStatus == "COMPLETED") {
        return ValidationResult.error("No se pueden editar resultados de atenciones finalizadas")
    }

    // 3. Validar nuevo valor
    if (newValue.length > 50) {
        return ValidationResult.error("El valor no puede superar 50 caracteres")
    }

    if (newValue.isBlank()) {
        return ValidationResult.error("El valor no puede estar vacío")
    }

    return ValidationResult.success()
}
```

---

### RF-LAB-05: Inactivar Resultado de Laboratorio

**Descripción:**
Como doctor, QUIERO inactivar (eliminar lógicamente) un resultado de laboratorio, PARA mantener la integridad del historial clínico sin borrar información permanentemente.

**Precondiciones:**
1. El usuario debe tener perfil de doctor activo
2. El resultado de laboratorio debe existir y estar en estado ACTIVE
3. La cita o emergencia asociada NO debe estar en estado COMPLETED

**Flujo Normal:**
1. El doctor accede al historial de laboratorio del paciente
2. El sistema muestra los resultados activos
3. El doctor selecciona el resultado a eliminar
4. El sistema solicita confirmación explicando que el resultado será marcado como INACTIVE
5. El doctor confirma la eliminación
6. El sistema cambia el `status` del resultado a 'INACTIVE'
7. El sistema mantiene todas las recomendaciones asociadas (no se eliminan)
8. El sistema muestra mensaje de confirmación

**Postcondiciones:**
- El resultado cambia a estado INACTIVE
- El resultado ya no aparece en listados de resultados activos
- El resultado permanece en el historial completo
- Las recomendaciones asociadas se mantienen

**Criterios de Aceptación:**
- ✓ No se borra físicamente el registro de la base de datos
- ✓ Solo se modifica el campo `status` a 'INACTIVE'
- ✓ No se permite inactivar si la atención está finalizada (COMPLETED)
- ✓ Sistema solicita confirmación antes de proceder
- ✓ Las recomendaciones asociadas se conservan
- ✓ Mensaje de confirmación clara al usuario

**Validaciones:**
```kotlin
fun validateLaboratoryInactivation(
    labResultId: Int,
    currentStatus: String,
    appointmentStatus: String? = null,
    emergencyStatus: String? = null
): ValidationResult {
    // 1. Validar que el resultado esté activo
    if (currentStatus != "ACTIVE") {
        return ValidationResult.error("El resultado ya está inactivo")
    }

    // 2. Validar estado de atención
    if (appointmentStatus == "COMPLETED" || emergencyStatus == "COMPLETED") {
        return ValidationResult.error("No se pueden eliminar resultados de atenciones finalizadas")
    }

    return ValidationResult.success()
}
```

---

## 4. ARQUITECTURA DE LA SOLUCIÓN

### 4.1 Patrón de Arquitectura: MVVM (Model-View-ViewModel)

```
┌─────────────────────────────────────────────────────────────┐
│                         PRESENTATION                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐      │
│  │ Laboratory   │  │ Laboratory   │  │ Laboratory   │      │
│  │ List         │  │ Register     │  │ Detail       │      │
│  │ Activity     │  │ Activity     │  │ Activity     │      │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘      │
│         │                  │                  │              │
│         └──────────────────┴──────────────────┘              │
│                            │                                 │
├────────────────────────────┼─────────────────────────────────┤
│                       VIEWMODEL                              │
│                 ┌──────────┴───────────┐                     │
│                 │ LaboratoryViewModel  │                     │
│                 │ - LiveData<Results>  │                     │
│                 │ - StateFlow         │                     │
│                 └──────────┬───────────┘                     │
│                            │                                 │
├────────────────────────────┼─────────────────────────────────┤
│                         DOMAIN                               │
│         ┌──────────────────┴──────────────────┐              │
│         │                                      │              │
│  ┌──────┴────────┐                    ┌───────┴────────┐     │
│  │ Use Cases     │                    │   Validators   │     │
│  │ - Register    │                    │ - Validate     │     │
│  │ - Update      │                    │   Registration │     │
│  │ - Query       │                    │ - Validate     │     │
│  │ - Inactivate  │                    │   Update       │     │
│  └───────┬───────┘                    └────────────────┘     │
│          │                                                    │
├──────────┼────────────────────────────────────────────────────┤
│        DATA                                                   │
│   ┌─────┴──────┐                                              │
│   │ Repository │                                              │
│   └─────┬──────┘                                              │
│         │                                                      │
│  ┌──────┴───────────┐                                         │
│  │                  │                                         │
│  │  ┌───────────┐   │   ┌──────────────┐                     │
│  │  │ Local DB  │───────│ SQLiteHelper │                     │
│  │  │ (SQLite)  │   │   └──────────────┘                     │
│  │  └───────────┘   │                                         │
│  │                  │                                         │
│  └──────────────────┘                                         │
└────────────────────────────────────────────────────────────────┘
```

### 4.2 Componentes Principales

#### **4.2.1 Capa de Datos (Data Layer)**

**DatabaseHelper.kt** - Gestión de base de datos SQLite
```kotlin
class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context, DATABASE_NAME, null, DATABASE_VERSION
) {
    companion object {
        private const val DATABASE_NAME = "healthtrack.db"
        private const val DATABASE_VERSION = 1

        // Tabla LABORATORY_RESULT
        const val TABLE_LAB_RESULT = "LABORATORY_RESULT"
        const val COL_LAB_ID = "id"
        const val COL_LAB_TREATMENT_DETAIL = "id_treatment_details"
        const val COL_LAB_VALUE = "value"
        const val COL_LAB_STATUS = "status"

        // Tabla LABORATORY_RECOMENDATION
        const val TABLE_LAB_RECOMENDATION = "LABORATORY_RECOMENDATION"
        const val COL_REC_ID = "id"
        const val COL_REC_LAB_RESULT = "id_laboratory_result"
        const val COL_REC_TEXT = "recomendation"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Crear tabla LABORATORY_RESULT
        val createLabResultTable = """
            CREATE TABLE $TABLE_LAB_RESULT (
                $COL_LAB_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LAB_TREATMENT_DETAIL INTEGER NOT NULL,
                $COL_LAB_VALUE TEXT(50) NOT NULL,
                $COL_LAB_STATUS TEXT(10) NOT NULL DEFAULT 'ACTIVE',
                FOREIGN KEY ($COL_LAB_TREATMENT_DETAIL)
                    REFERENCES TREATMENT_DETAILS(id),
                CHECK ($COL_LAB_STATUS IN ('ACTIVE', 'INACTIVE'))
            )
        """.trimIndent()

        // Crear tabla LABORATORY_RECOMENDATION
        val createLabRecomendationTable = """
            CREATE TABLE $TABLE_LAB_RECOMENDATION (
                $COL_REC_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_REC_LAB_RESULT INTEGER NOT NULL,
                $COL_REC_TEXT TEXT(100) NOT NULL,
                FOREIGN KEY ($COL_REC_LAB_RESULT)
                    REFERENCES $TABLE_LAB_RESULT($COL_LAB_ID)
            )
        """.trimIndent()

        db.execSQL(createLabResultTable)
        db.execSQL(createLabRecomendationTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_LAB_RECOMENDATION")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_LAB_RESULT")
        onCreate(db)
    }
}
```

**Models.kt** - Modelos de datos
```kotlin
data class LaboratoryResult(
    val id: Int = 0,
    val idTreatmentDetails: Int,
    val value: String,
    val status: String = "ACTIVE"
)

data class LaboratoryRecomendation(
    val id: Int = 0,
    val idLaboratoryResult: Int,
    val recomendation: String
)

// Modelo extendido para visualización
data class LaboratoryResultDetail(
    val id: Int,
    val idTreatmentDetails: Int,
    val value: String,
    val status: String,
    val appointmentDate: String,
    val patientName: String,
    val patientDocument: String,
    val serviceName: String,
    val componentName: String,
    val recomendations: List<LaboratoryRecomendation>
)
```

**LaboratoryRepository.kt** - Repositorio de datos
```kotlin
class LaboratoryRepository(private val dbHelper: DatabaseHelper) {

    // Insertar resultado de laboratorio
    fun insertLaboratoryResult(result: LaboratoryResult): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COL_LAB_TREATMENT_DETAIL, result.idTreatmentDetails)
            put(COL_LAB_VALUE, result.value.uppercase()) // Conversión a mayúsculas
            put(COL_LAB_STATUS, result.status)
        }
        return db.insert(TABLE_LAB_RESULT, null, values)
    }

    // Actualizar resultado de laboratorio
    fun updateLaboratoryResult(id: Int, newValue: String): Int {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COL_LAB_VALUE, newValue.uppercase()) // Conversión a mayúsculas
        }
        return db.update(
            TABLE_LAB_RESULT,
            values,
            "$COL_LAB_ID = ?",
            arrayOf(id.toString())
        )
    }

    // Inactivar resultado de laboratorio
    fun inactivateLaboratoryResult(id: Int): Int {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COL_LAB_STATUS, "INACTIVE")
        }
        return db.update(
            TABLE_LAB_RESULT,
            values,
            "$COL_LAB_ID = ?",
            arrayOf(id.toString())
        )
    }

    // Consultar resultados por documento de paciente
    fun getLaboratoryResultsByPatientDocument(document: String): List<LaboratoryResultDetail> {
        val db = dbHelper.readableDatabase
        val results = mutableListOf<LaboratoryResultDetail>()

        val query = """
            SELECT
                lr.id,
                lr.id_treatment_details,
                lr.value,
                lr.status,
                a.date as appointment_date,
                p.first_name || ' ' || p.last_name as patient_name,
                p.document as patient_document,
                st.name as service_name,
                tc.name as component_name
            FROM LABORATORY_RESULT lr
            INNER JOIN TREATMENT_DETAILS td ON lr.id_treatment_details = td.id
            INNER JOIN TREATMENT_COMPONENT tc ON td.id_treatment_component = tc.id
            INNER JOIN SERVICES_TYPE st ON tc.id_services_type = st.id
            INNER JOIN TREATMENT t ON td.id_treatment = t.id
            LEFT JOIN APPOINTMENT a ON t.id_appointment = a.id
            INNER JOIN PATIENT p ON a.id_patient = p.id
            WHERE p.document = ?
            AND st.laboratory = 'YES'
            ORDER BY a.date DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(document))

        if (cursor.moveToFirst()) {
            do {
                val resultId = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val recomendations = getRecomendationsByResultId(resultId)

                results.add(
                    LaboratoryResultDetail(
                        id = resultId,
                        idTreatmentDetails = cursor.getInt(cursor.getColumnIndexOrThrow("id_treatment_details")),
                        value = cursor.getString(cursor.getColumnIndexOrThrow("value")),
                        status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                        appointmentDate = cursor.getString(cursor.getColumnIndexOrThrow("appointment_date")),
                        patientName = cursor.getString(cursor.getColumnIndexOrThrow("patient_name")),
                        patientDocument = cursor.getString(cursor.getColumnIndexOrThrow("patient_document")),
                        serviceName = cursor.getString(cursor.getColumnIndexOrThrow("service_name")),
                        componentName = cursor.getString(cursor.getColumnIndexOrThrow("component_name")),
                        recomendations = recomendations
                    )
                )
            } while (cursor.moveToNext())
        }

        cursor.close()
        return results
    }

    // Insertar recomendación
    fun insertRecomendation(recomendation: LaboratoryRecomendation): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COL_REC_LAB_RESULT, recomendation.idLaboratoryResult)
            put(COL_REC_TEXT, recomendation.recomendation.uppercase())
        }
        return db.insert(TABLE_LAB_RECOMENDATION, null, values)
    }

    // Obtener recomendaciones por resultado
    private fun getRecomendationsByResultId(resultId: Int): List<LaboratoryRecomendation> {
        val db = dbHelper.readableDatabase
        val recomendations = mutableListOf<LaboratoryRecomendation>()

        val cursor = db.query(
            TABLE_LAB_RECOMENDATION,
            null,
            "$COL_REC_LAB_RESULT = ?",
            arrayOf(resultId.toString()),
            null,
            null,
            "$COL_REC_ID ASC"
        )

        if (cursor.moveToFirst()) {
            do {
                recomendations.add(
                    LaboratoryRecomendation(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REC_ID)),
                        idLaboratoryResult = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REC_LAB_RESULT)),
                        recomendation = cursor.getString(cursor.getColumnIndexOrThrow(COL_REC_TEXT))
                    )
                )
            } while (cursor.moveToNext())
        }

        cursor.close()
        return recomendations
    }

    // Validar si el tratamiento corresponde a laboratorio
    fun isLaboratoryService(idTreatmentDetail: Int): Boolean {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT st.laboratory
            FROM TREATMENT_DETAILS td
            INNER JOIN TREATMENT_COMPONENT tc ON td.id_treatment_component = tc.id
            INNER JOIN SERVICES_TYPE st ON tc.id_services_type = st.id
            WHERE td.id = ?
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(idTreatmentDetail.toString()))
        var isLaboratory = false

        if (cursor.moveToFirst()) {
            isLaboratory = cursor.getString(0) == "YES"
        }

        cursor.close()
        return isLaboratory
    }

    // Obtener estado de la cita/emergencia
    fun getAppointmentStatus(idTreatmentDetail: Int): String? {
        val db = dbHelper.readableDatabase
        val query = """
            SELECT ast.status
            FROM TREATMENT_DETAILS td
            INNER JOIN TREATMENT t ON td.id_treatment = t.id
            LEFT JOIN APPOINTMENT a ON t.id_appointment = a.id
            LEFT JOIN APPOINTMENT_STATUS ast ON a.id = ast.id_appointment
            WHERE td.id = ?
            ORDER BY ast.id DESC
            LIMIT 1
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(idTreatmentDetail.toString()))
        var status: String? = null

        if (cursor.moveToFirst()) {
            status = cursor.getString(0)
        }

        cursor.close()
        return status
    }
}
```

---

#### **4.2.2 Capa de Dominio (Domain Layer)**

**LaboratoryValidator.kt** - Validaciones de negocio
```kotlin
object LaboratoryValidator {

    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val message: String) : ValidationResult()
    }

    fun validateLaboratoryRegistration(
        idTreatmentDetail: Int,
        value: String,
        isLaboratoryService: Boolean,
        appointmentStatus: String?
    ): ValidationResult {
        // 1. Validar que el servicio sea de laboratorio
        if (!isLaboratoryService) {
            return ValidationResult.Error("El servicio seleccionado no es de laboratorio")
        }

        // 2. Validar estado de cita/emergencia
        if (appointmentStatus == "COMPLETED") {
            return ValidationResult.Error("No se pueden registrar resultados en atenciones finalizadas")
        }

        // 3. Validar longitud del valor
        if (value.length > 50) {
            return ValidationResult.Error("El valor no puede superar 50 caracteres")
        }

        // 4. Validar que no esté vacío
        if (value.isBlank()) {
            return ValidationResult.Error("Debe ingresar un valor para el resultado")
        }

        return ValidationResult.Success
    }

    fun validateRecomendationRegistration(
        recomendation: String,
        labResultStatus: String,
        appointmentStatus: String?
    ): ValidationResult {
        // 1. Validar que el resultado esté activo
        if (labResultStatus != "ACTIVE") {
            return ValidationResult.Error("Solo se pueden agregar recomendaciones a resultados activos")
        }

        // 2. Validar estado de cita/emergencia
        if (appointmentStatus == "COMPLETED") {
            return ValidationResult.Error("No se pueden agregar recomendaciones en atenciones finalizadas")
        }

        // 3. Validar longitud
        if (recomendation.length > 100) {
            return ValidationResult.Error("La recomendación no puede superar 100 caracteres")
        }

        // 4. Validar que no esté vacía
        if (recomendation.isBlank()) {
            return ValidationResult.Error("Debe ingresar una recomendación")
        }

        return ValidationResult.Success
    }

    fun validateLaboratoryUpdate(
        newValue: String,
        currentStatus: String,
        appointmentStatus: String?
    ): ValidationResult {
        // 1. Validar que el resultado esté activo
        if (currentStatus != "ACTIVE") {
            return ValidationResult.Error("Solo se pueden editar resultados activos")
        }

        // 2. Validar estado de atención
        if (appointmentStatus == "COMPLETED") {
            return ValidationResult.Error("No se pueden editar resultados de atenciones finalizadas")
        }

        // 3. Validar nuevo valor
        if (newValue.length > 50) {
            return ValidationResult.Error("El valor no puede superar 50 caracteres")
        }

        if (newValue.isBlank()) {
            return ValidationResult.Error("El valor no puede estar vacío")
        }

        return ValidationResult.Success
    }

    fun validateLaboratoryInactivation(
        currentStatus: String,
        appointmentStatus: String?
    ): ValidationResult {
        // 1. Validar que el resultado esté activo
        if (currentStatus != "ACTIVE") {
            return ValidationResult.Error("El resultado ya está inactivo")
        }

        // 2. Validar estado de atención
        if (appointmentStatus == "COMPLETED") {
            return ValidationResult.Error("No se pueden eliminar resultados de atenciones finalizadas")
        }

        return ValidationResult.Success
    }
}
```

**UseCases.kt** - Casos de uso
```kotlin
class RegisterLaboratoryResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(result: LaboratoryResult): Result<Long> {
        return try {
            // Validaciones
            val isLabService = repository.isLaboratoryService(result.idTreatmentDetails)
            val appointmentStatus = repository.getAppointmentStatus(result.idTreatmentDetails)

            val validation = LaboratoryValidator.validateLaboratoryRegistration(
                result.idTreatmentDetails,
                result.value,
                isLabService,
                appointmentStatus
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val id = repository.insertLaboratoryResult(result)
                    Result.success(id)
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class UpdateLaboratoryResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(id: Int, newValue: String, currentStatus: String): Result<Int> {
        return try {
            val appointmentStatus = repository.getAppointmentStatus(id)

            val validation = LaboratoryValidator.validateLaboratoryUpdate(
                newValue,
                currentStatus,
                appointmentStatus
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val rows = repository.updateLaboratoryResult(id, newValue)
                    Result.success(rows)
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class InactivateLaboratoryResultUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(id: Int, currentStatus: String): Result<Int> {
        return try {
            val appointmentStatus = repository.getAppointmentStatus(id)

            val validation = LaboratoryValidator.validateLaboratoryInactivation(
                currentStatus,
                appointmentStatus
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val rows = repository.inactivateLaboratoryResult(id)
                    Result.success(rows)
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class GetLaboratoryHistoryUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(patientDocument: String): Result<List<LaboratoryResultDetail>> {
        return try {
            val results = repository.getLaboratoryResultsByPatientDocument(patientDocument)
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class RegisterRecomendationUseCase(
    private val repository: LaboratoryRepository
) {
    operator fun invoke(recomendation: LaboratoryRecomendation, labResultStatus: String): Result<Long> {
        return try {
            val appointmentStatus = repository.getAppointmentStatus(recomendation.idLaboratoryResult)

            val validation = LaboratoryValidator.validateRecomendationRegistration(
                recomendation.recomendation,
                labResultStatus,
                appointmentStatus
            )

            when (validation) {
                is LaboratoryValidator.ValidationResult.Success -> {
                    val id = repository.insertRecomendation(recomendation)
                    Result.success(id)
                }
                is LaboratoryValidator.ValidationResult.Error -> {
                    Result.failure(Exception(validation.message))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

---

#### **4.2.3 Capa de Presentación (Presentation Layer)**

**LaboratoryViewModel.kt** - ViewModel
```kotlin
class LaboratoryViewModel(
    private val registerLabResultUseCase: RegisterLaboratoryResultUseCase,
    private val updateLabResultUseCase: UpdateLaboratoryResultUseCase,
    private val inactivateLabResultUseCase: InactivateLaboratoryResultUseCase,
    private val getLabHistoryUseCase: GetLaboratoryHistoryUseCase,
    private val registerRecomendationUseCase: RegisterRecomendationUseCase
) : ViewModel() {

    private val _laboratoryResults = MutableLiveData<List<LaboratoryResultDetail>>()
    val laboratoryResults: LiveData<List<LaboratoryResultDetail>> = _laboratoryResults

    private val _operationResult = MutableLiveData<Result<String>>()
    val operationResult: LiveData<Result<String>> = _operationResult

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    fun registerLaboratoryResult(result: LaboratoryResult) {
        viewModelScope.launch {
            _loading.value = true
            val result = registerLabResultUseCase(result)
            _operationResult.value = result.map { "Resultado registrado exitosamente" }
            _loading.value = false
        }
    }

    fun updateLaboratoryResult(id: Int, newValue: String, currentStatus: String) {
        viewModelScope.launch {
            _loading.value = true
            val result = updateLabResultUseCase(id, newValue, currentStatus)
            _operationResult.value = result.map { "Resultado actualizado exitosamente" }
            _loading.value = false
        }
    }

    fun inactivateLaboratoryResult(id: Int, currentStatus: String) {
        viewModelScope.launch {
            _loading.value = true
            val result = inactivateLabResultUseCase(id, currentStatus)
            _operationResult.value = result.map { "Resultado inactivado exitosamente" }
            _loading.value = false
        }
    }

    fun getLaboratoryHistory(patientDocument: String) {
        viewModelScope.launch {
            _loading.value = true
            val result = getLabHistoryUseCase(patientDocument)
            result.onSuccess { _laboratoryResults.value = it }
            result.onFailure { _operationResult.value = Result.failure(it) }
            _loading.value = false
        }
    }

    fun registerRecomendation(recomendation: LaboratoryRecomendation, labResultStatus: String) {
        viewModelScope.launch {
            _loading.value = true
            val result = registerRecomendationUseCase(recomendation, labResultStatus)
            _operationResult.value = result.map { "Recomendación registrada exitosamente" }
            _loading.value = false
        }
    }
}
```

---

### 4.3 Flujo de Navegación

```
┌─────────────────────┐
│   MainActivity      │
│   (Menu Principal)  │
└──────────┬──────────┘
           │
           ├─ Opción: "Gestión de Laboratorio"
           │
           ▼
┌──────────────────────────────┐
│ LaboratorySearchActivity     │
│ - Buscar paciente por doc    │
│ - Mostrar info básica        │
└──────────┬───────────────────┘
           │
           ├─ Paciente encontrado
           │
           ▼
┌──────────────────────────────────────┐
│ LaboratoryPatientActivity            │
│ - Ver historial completo             │
│ - Opciones:                          │
│   • Registrar nuevo resultado        │
│   • Ver detalle de resultado         │
│   • Filtrar por fecha/estado         │
└──────┬─────────────────┬─────────────┘
       │                 │
       │                 └─ Ver detalle
       │                   │
       │                   ▼
       │          ┌────────────────────────────┐
       │          │ LaboratoryDetailActivity   │
       │          │ - Ver resultado completo   │
       │          │ - Ver recomendaciones      │
       │          │ - Opciones:                │
       │          │   • Editar valor           │
       │          │   • Agregar recomendación  │
       │          │   • Inactivar resultado    │
       │          └────────────────────────────┘
       │
       └─ Registrar nuevo
         │
         ▼
┌──────────────────────────────────────┐
│ LaboratoryRegisterActivity           │
│ - Seleccionar cita/emergencia        │
│ - Seleccionar tratamiento de lab     │
│ - Ingresar valor del resultado       │
│ - Confirmar registro                 │
└──────────────────────────────────────┘
```

---

## 5. DISEÑO DE INTERFAZ DE USUARIO (UI/UX)

### 5.1 Paleta de Colores (Según Especificación)

```xml
<!-- colors.xml -->
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Primary Colors -->
    <color name="brown_clay">#8D6E63</color>
    <color name="dark_brown">#5D4037</color>

    <!-- Accent -->
    <color name="terracotta">#D47F50</color>

    <!-- Background -->
    <color name="beige_sand">#EFEBE9</color>
    <color name="soft_taupe">#D7CCC8</color>

    <!-- Text -->
    <color name="charcoal">#3E2723</color>
    <color name="coffee_gray">#6D4C41</color>
    <color name="off_white">#FFF8E1</color>

    <!-- Status Colors -->
    <color name="status_active">#4CAF50</color>
    <color name="status_inactive">#9E9E9E</color>
</resources>
```

### 5.2 Wireframes y Layouts

#### **5.2.1 LaboratorySearchActivity - Búsqueda de Paciente**

**activity_laboratory_search.xml**
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@color/beige_sand">

    <!-- AppBar -->
    <androidx.appcompat.widget.Toolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="?attr/actionBarSize"
        android:background="@color/brown_clay"
        android:theme="@style/ThemeOverlay.AppCompat.Dark.ActionBar"
        app:title="Gestión de Laboratorio"
        app:titleTextColor="@color/off_white" />

    <!-- Contenido Principal -->
    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:padding="16dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical">

            <!-- Card de Búsqueda -->
            <androidx.cardview.widget.CardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Buscar Paciente"
                        android:textColor="@color/charcoal"
                        android:textSize="18sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="16dp" />

                    <com.google.android.material.textfield.TextInputLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Documento de Identidad"
                        app:boxBackgroundColor="@color/off_white"
                        app:boxBackgroundMode="filled"
                        style="@style/Widget.MaterialComponents.TextInputLayout.FilledBox">

                        <com.google.android.material.textfield.TextInputEditText
                            android:id="@+id/editTextDocument"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="number"
                            android:textColor="@color/charcoal"
                            android:maxLength="20" />
                    </com.google.android.material.textfield.TextInputLayout>

                    <Button
                        android:id="@+id/btnSearchPatient"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:layout_marginTop="16dp"
                        android:backgroundTint="@color/terracotta"
                        android:text="BUSCAR PACIENTE"
                        android:textColor="@color/off_white"
                        android:textStyle="bold" />
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- Card de Información del Paciente (Inicialmente oculta) -->
            <androidx.cardview.widget.CardView
                android:id="@+id/cardPatientInfo"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:visibility="gone"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Información del Paciente"
                        android:textColor="@color/charcoal"
                        android:textSize="18sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="12dp" />

                    <TextView
                        android:id="@+id/textPatientName"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:textColor="@color/charcoal"
                        android:textSize="14sp"
                        android:layout_marginBottom="4dp" />

                    <TextView
                        android:id="@+id/textPatientDocument"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:textColor="@color/coffee_gray"
                        android:textSize="14sp"
                        android:layout_marginBottom="4dp" />

                    <TextView
                        android:id="@+id/textPatientBirthdate"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:textColor="@color/coffee_gray"
                        android:textSize="14sp"
                        android:layout_marginBottom="16dp" />

                    <Button
                        android:id="@+id/btnViewHistory"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="@color/terracotta"
                        android:text="VER HISTORIAL DE LABORATORIO"
                        android:textColor="@color/off_white" />
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- ProgressBar -->
            <ProgressBar
                android:id="@+id/progressBar"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="center"
                android:layout_marginTop="24dp"
                android:visibility="gone" />
        </LinearLayout>
    </ScrollView>
</LinearLayout>
```

---

#### **5.2.2 LaboratoryHistoryActivity - Historial de Laboratorio**

**activity_laboratory_history.xml**
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@color/beige_sand">

    <!-- AppBar -->
    <androidx.appcompat.widget.Toolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="?attr/actionBarSize"
        android:background="@color/brown_clay"
        app:title="Historial de Laboratorio"
        app:titleTextColor="@color/off_white" />

    <!-- Información del Paciente (Header) -->
    <androidx.cardview.widget.CardView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_margin="16dp"
        app:cardBackgroundColor="@color/soft_taupe"
        app:cardCornerRadius="8dp"
        app:cardElevation="4dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="12dp">

            <TextView
                android:id="@+id/textPatientName"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:textColor="@color/charcoal"
                android:textSize="16sp"
                android:textStyle="bold" />

            <TextView
                android:id="@+id/textPatientDocument"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:textColor="@color/coffee_gray"
                android:textSize="14sp" />
        </LinearLayout>
    </androidx.cardview.widget.CardView>

    <!-- Filtros -->
    <HorizontalScrollView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:paddingStart="16dp"
        android:paddingEnd="16dp"
        android:scrollbars="none">

        <com.google.android.material.chip.ChipGroup
            android:id="@+id/chipGroupFilters"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content">

            <com.google.android.material.chip.Chip
                android:id="@+id/chipAll"
                style="@style/Widget.MaterialComponents.Chip.Choice"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:checked="true"
                android:text="Todos"
                android:textColor="@color/charcoal"
                app:chipBackgroundColor="@color/terracotta" />

            <com.google.android.material.chip.Chip
                android:id="@+id/chipActive"
                style="@style/Widget.MaterialComponents.Chip.Choice"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Activos"
                android:textColor="@color/charcoal" />

            <com.google.android.material.chip.Chip
                android:id="@+id/chipInactive"
                style="@style/Widget.MaterialComponents.Chip.Choice"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Inactivos"
                android:textColor="@color/charcoal" />
        </com.google.android.material.chip.ChipGroup>
    </HorizontalScrollView>

    <!-- Lista de Resultados -->
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/recyclerViewResults"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:padding="16dp"
        app:layoutManager="androidx.recyclerview.widget.LinearLayoutManager" />

    <!-- Floating Action Button -->
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fabAddResult"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom|end"
        android:layout_margin="16dp"
        android:contentDescription="Agregar Resultado"
        android:src="@drawable/ic_add"
        app:backgroundTint="@color/terracotta"
        app:tint="@color/off_white" />

    <!-- ProgressBar -->
    <ProgressBar
        android:id="@+id/progressBar"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center"
        android:visibility="gone" />
</LinearLayout>
```

**item_laboratory_result.xml** (Item del RecyclerView)
```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginBottom="8dp"
    app:cardBackgroundColor="@color/soft_taupe"
    app:cardCornerRadius="8dp"
    app:cardElevation="2dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="12dp">

        <!-- Header: Fecha y Estado -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="8dp">

            <TextView
                android:id="@+id/textDate"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:textColor="@color/coffee_gray"
                android:textSize="12sp"
                android:textStyle="bold" />

            <TextView
                android:id="@+id/textStatus"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:paddingStart="8dp"
                android:paddingEnd="8dp"
                android:paddingTop="2dp"
                android:paddingBottom="2dp"
                android:textColor="@color/off_white"
                android:textSize="11sp"
                android:textStyle="bold"
                android:background="@drawable/bg_status_chip" />
        </LinearLayout>

        <!-- Servicio y Componente -->
        <TextView
            android:id="@+id/textServiceName"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textColor="@color/charcoal"
            android:textSize="14sp"
            android:textStyle="bold"
            android:layout_marginBottom="4dp" />

        <TextView
            android:id="@+id/textComponentName"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:textColor="@color/coffee_gray"
            android:textSize="13sp"
            android:layout_marginBottom="8dp" />

        <!-- Valor del Resultado -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:background="@color/beige_sand"
            android:padding="8dp">

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Resultado: "
                android:textColor="@color/coffee_gray"
                android:textSize="13sp" />

            <TextView
                android:id="@+id/textResultValue"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:textColor="@color/charcoal"
                android:textSize="13sp"
                android:textStyle="bold" />
        </LinearLayout>

        <!-- Recomendaciones (si existen) -->
        <TextView
            android:id="@+id/textRecomendationsCount"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:textColor="@color/terracotta"
            android:textSize="12sp"
            android:textStyle="bold"
            android:visibility="gone" />
    </LinearLayout>
</androidx.cardview.widget.CardView>
```

---

#### **5.2.3 LaboratoryRegisterActivity - Registrar Resultado**

**activity_laboratory_register.xml**
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@color/beige_sand">

    <!-- AppBar -->
    <androidx.appcompat.widget.Toolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="?attr/actionBarSize"
        android:background="@color/brown_clay"
        app:title="Registrar Resultado"
        app:titleTextColor="@color/off_white" />

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:padding="16dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical">

            <!-- Paso 1: Seleccionar Cita/Emergencia -->
            <androidx.cardview.widget.CardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Paso 1: Seleccionar Atención"
                        android:textColor="@color/charcoal"
                        android:textSize="16sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="12dp" />

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Tipo de Atención"
                        android:textColor="@color/coffee_gray"
                        android:textSize="14sp"
                        android:layout_marginBottom="8dp" />

                    <RadioGroup
                        android:id="@+id/radioGroupAttentionType"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:layout_marginBottom="12dp">

                        <RadioButton
                            android:id="@+id/radioAppointment"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="Cita"
                            android:textColor="@color/charcoal"
                            android:checked="true" />

                        <RadioButton
                            android:id="@+id/radioEmergency"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="Emergencia"
                            android:textColor="@color/charcoal" />
                    </RadioGroup>

                    <com.google.android.material.textfield.TextInputLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Seleccionar Atención"
                        app:boxBackgroundColor="@color/off_white"
                        app:boxBackgroundMode="filled"
                        style="@style/Widget.MaterialComponents.TextInputLayout.FilledBox.ExposedDropdownMenu">

                        <AutoCompleteTextView
                            android:id="@+id/spinnerAttention"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="none"
                            android:textColor="@color/charcoal" />
                    </com.google.android.material.textfield.TextInputLayout>
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- Paso 2: Seleccionar Tratamiento de Laboratorio -->
            <androidx.cardview.widget.CardView
                android:id="@+id/cardStep2"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                android:visibility="gone"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Paso 2: Seleccionar Examen de Laboratorio"
                        android:textColor="@color/charcoal"
                        android:textSize="16sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="12dp" />

                    <com.google.android.material.textfield.TextInputLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Seleccionar Examen"
                        app:boxBackgroundColor="@color/off_white"
                        app:boxBackgroundMode="filled"
                        style="@style/Widget.MaterialComponents.TextInputLayout.FilledBox.ExposedDropdownMenu">

                        <AutoCompleteTextView
                            android:id="@+id/spinnerTreatmentDetail"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="none"
                            android:textColor="@color/charcoal" />
                    </com.google.android.material.textfield.TextInputLayout>
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- Paso 3: Ingresar Resultado -->
            <androidx.cardview.widget.CardView
                android:id="@+id/cardStep3"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                android:visibility="gone"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Paso 3: Ingresar Resultado"
                        android:textColor="@color/charcoal"
                        android:textSize="16sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="12dp" />

                    <com.google.android.material.textfield.TextInputLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:hint="Valor del Resultado"
                        app:boxBackgroundColor="@color/off_white"
                        app:boxBackgroundMode="filled"
                        app:counterEnabled="true"
                        app:counterMaxLength="50"
                        style="@style/Widget.MaterialComponents.TextInputLayout.FilledBox">

                        <com.google.android.material.textfield.TextInputEditText
                            android:id="@+id/editTextResultValue"
                            android:layout_width="match_parent"
                            android:layout_height="wrap_content"
                            android:inputType="textCapCharacters"
                            android:textColor="@color/charcoal"
                            android:maxLength="50" />
                    </com.google.android.material.textfield.TextInputLayout>

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="* El valor se almacenará automáticamente en MAYÚSCULAS"
                        android:textColor="@color/coffee_gray"
                        android:textSize="11sp"
                        android:layout_marginTop="8dp"
                        android:layout_marginBottom="16dp" />

                    <Button
                        android:id="@+id/btnRegister"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="@color/terracotta"
                        android:text="REGISTRAR RESULTADO"
                        android:textColor="@color/off_white"
                        android:textStyle="bold" />
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- ProgressBar -->
            <ProgressBar
                android:id="@+id/progressBar"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="center"
                android:layout_marginTop="24dp"
                android:visibility="gone" />
        </LinearLayout>
    </ScrollView>
</LinearLayout>
```

---

#### **5.2.4 LaboratoryDetailActivity - Detalle del Resultado**

**activity_laboratory_detail.xml**
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@color/beige_sand">

    <!-- AppBar -->
    <androidx.appcompat.widget.Toolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="?attr/actionBarSize"
        android:background="@color/brown_clay"
        app:title="Detalle del Resultado"
        app:titleTextColor="@color/off_white" />

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:padding="16dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical">

            <!-- Información del Resultado -->
            <androidx.cardview.widget.CardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Información del Resultado"
                        android:textColor="@color/charcoal"
                        android:textSize="18sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="12dp" />

                    <!-- Fecha -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:layout_marginBottom="8dp">

                        <TextView
                            android:layout_width="120dp"
                            android:layout_height="wrap_content"
                            android:text="Fecha:"
                            android:textColor="@color/coffee_gray"
                            android:textSize="14sp" />

                        <TextView
                            android:id="@+id/textDate"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:textColor="@color/charcoal"
                            android:textSize="14sp"
                            android:textStyle="bold" />
                    </LinearLayout>

                    <!-- Servicio -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:layout_marginBottom="8dp">

                        <TextView
                            android:layout_width="120dp"
                            android:layout_height="wrap_content"
                            android:text="Servicio:"
                            android:textColor="@color/coffee_gray"
                            android:textSize="14sp" />

                        <TextView
                            android:id="@+id/textServiceName"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:textColor="@color/charcoal"
                            android:textSize="14sp" />
                    </LinearLayout>

                    <!-- Componente -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:layout_marginBottom="8dp">

                        <TextView
                            android:layout_width="120dp"
                            android:layout_height="wrap_content"
                            android:text="Examen:"
                            android:textColor="@color/coffee_gray"
                            android:textSize="14sp" />

                        <TextView
                            android:id="@+id/textComponentName"
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:textColor="@color/charcoal"
                            android:textSize="14sp" />
                    </LinearLayout>

                    <!-- Resultado -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="vertical"
                        android:background="@color/beige_sand"
                        android:padding="12dp"
                        android:layout_marginTop="8dp">

                        <TextView
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="RESULTADO"
                            android:textColor="@color/coffee_gray"
                            android:textSize="12sp"
                            android:textStyle="bold"
                            android:layout_marginBottom="4dp" />

                        <TextView
                            android:id="@+id/textResultValue"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:textColor="@color/charcoal"
                            android:textSize="16sp"
                            android:textStyle="bold" />
                    </LinearLayout>

                    <!-- Estado -->
                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:layout_marginTop="12dp">

                        <TextView
                            android:layout_width="120dp"
                            android:layout_height="wrap_content"
                            android:text="Estado:"
                            android:textColor="@color/coffee_gray"
                            android:textSize="14sp" />

                        <TextView
                            android:id="@+id/textStatus"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:paddingStart="8dp"
                            android:paddingEnd="8dp"
                            android:paddingTop="2dp"
                            android:paddingBottom="2dp"
                            android:textColor="@color/off_white"
                            android:textSize="12sp"
                            android:textStyle="bold"
                            android:background="@drawable/bg_status_chip" />
                    </LinearLayout>
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- Recomendaciones -->
            <androidx.cardview.widget.CardView
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <LinearLayout
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:orientation="horizontal"
                        android:layout_marginBottom="12dp">

                        <TextView
                            android:layout_width="0dp"
                            android:layout_height="wrap_content"
                            android:layout_weight="1"
                            android:text="Recomendaciones Clínicas"
                            android:textColor="@color/charcoal"
                            android:textSize="18sp"
                            android:textStyle="bold" />

                        <Button
                            android:id="@+id/btnAddRecomendation"
                            style="@style/Widget.MaterialComponents.Button.TextButton"
                            android:layout_width="wrap_content"
                            android:layout_height="wrap_content"
                            android:text="+ Agregar"
                            android:textColor="@color/terracotta"
                            android:textStyle="bold" />
                    </LinearLayout>

                    <androidx.recyclerview.widget.RecyclerView
                        android:id="@+id/recyclerViewRecomendations"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        app:layoutManager="androidx.recyclerview.widget.LinearLayoutManager" />

                    <TextView
                        android:id="@+id/textNoRecomendations"
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="No hay recomendaciones registradas"
                        android:textColor="@color/coffee_gray"
                        android:textSize="14sp"
                        android:layout_gravity="center"
                        android:visibility="gone" />
                </LinearLayout>
            </androidx.cardview.widget.CardView>

            <!-- Acciones -->
            <androidx.cardview.widget.CardView
                android:id="@+id/cardActions"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginBottom="16dp"
                app:cardBackgroundColor="@color/soft_taupe"
                app:cardCornerRadius="8dp"
                app:cardElevation="4dp">

                <LinearLayout
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:orientation="vertical"
                    android:padding="16dp">

                    <TextView
                        android:layout_width="wrap_content"
                        android:layout_height="wrap_content"
                        android:text="Acciones"
                        android:textColor="@color/charcoal"
                        android:textSize="18sp"
                        android:textStyle="bold"
                        android:layout_marginBottom="12dp" />

                    <Button
                        android:id="@+id/btnEditResult"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:backgroundTint="@color/terracotta"
                        android:text="EDITAR RESULTADO"
                        android:textColor="@color/off_white"
                        android:layout_marginBottom="8dp" />

                    <Button
                        android:id="@+id/btnInactivateResult"
                        style="@style/Widget.MaterialComponents.Button.OutlinedButton"
                        android:layout_width="match_parent"
                        android:layout_height="wrap_content"
                        android:text="INACTIVAR RESULTADO"
                        android:textColor="@color/coffee_gray"
                        app:strokeColor="@color/coffee_gray" />
                </LinearLayout>
            </androidx.cardview.widget.CardView>
        </LinearLayout>
    </ScrollView>
</LinearLayout>
```

**item_recomendation.xml** (Item del RecyclerView de recomendaciones)
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="horizontal"
    android:background="@color/beige_sand"
    android:padding="12dp"
    android:layout_marginBottom="8dp">

    <ImageView
        android:layout_width="24dp"
        android:layout_height="24dp"
        android:src="@drawable/ic_note"
        android:tint="@color/terracotta"
        android:layout_marginEnd="12dp" />

    <TextView
        android:id="@+id/textRecomendation"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:textColor="@color/charcoal"
        android:textSize="13sp"
        android:lineSpacingMultiplier="1.2" />
</LinearLayout>
```

---

### 5.3 Componentes Reutilizables

**Drawable: bg_status_chip.xml**
```xml
<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_selected="true">
        <shape android:shape="rectangle">
            <solid android:color="@color/status_active" />
            <corners android:radius="12dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="@color/status_inactive" />
            <corners android:radius="12dp" />
        </shape>
    </item>
</selector>
```

---

## 6. ESCENARIOS DE PRUEBA

### 6.1 Pruebas Unitarias

#### **Test 1: Validación de Registro de Resultado**
```kotlin
@Test
fun `validate laboratory registration - should success when all conditions are met`() {
    // Arrange
    val idTreatmentDetail = 1
    val value = "GLUCOSA 95 MG/DL"
    val isLaboratoryService = true
    val appointmentStatus = "INPROGRESS"

    // Act
    val result = LaboratoryValidator.validateLaboratoryRegistration(
        idTreatmentDetail,
        value,
        isLaboratoryService,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Success)
}

@Test
fun `validate laboratory registration - should fail when service is not laboratory`() {
    // Arrange
    val idTreatmentDetail = 1
    val value = "RESULTADO"
    val isLaboratoryService = false
    val appointmentStatus = "PENDING"

    // Act
    val result = LaboratoryValidator.validateLaboratoryRegistration(
        idTreatmentDetail,
        value,
        isLaboratoryService,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Error)
    assertEquals(
        "El servicio seleccionado no es de laboratorio",
        (result as LaboratoryValidator.ValidationResult.Error).message
    )
}

@Test
fun `validate laboratory registration - should fail when appointment is completed`() {
    // Arrange
    val idTreatmentDetail = 1
    val value = "RESULTADO"
    val isLaboratoryService = true
    val appointmentStatus = "COMPLETED"

    // Act
    val result = LaboratoryValidator.validateLaboratoryRegistration(
        idTreatmentDetail,
        value,
        isLaboratoryService,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Error)
    assertEquals(
        "No se pueden registrar resultados en atenciones finalizadas",
        (result as LaboratoryValidator.ValidationResult.Error).message
    )
}

@Test
fun `validate laboratory registration - should fail when value exceeds 50 characters`() {
    // Arrange
    val idTreatmentDetail = 1
    val value = "A".repeat(51)
    val isLaboratoryService = true
    val appointmentStatus = "PENDING"

    // Act
    val result = LaboratoryValidator.validateLaboratoryRegistration(
        idTreatmentDetail,
        value,
        isLaboratoryService,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Error)
    assertEquals(
        "El valor no puede superar 50 caracteres",
        (result as LaboratoryValidator.ValidationResult.Error).message
    )
}

@Test
fun `validate laboratory registration - should fail when value is empty`() {
    // Arrange
    val idTreatmentDetail = 1
    val value = ""
    val isLaboratoryService = true
    val appointmentStatus = "PENDING"

    // Act
    val result = LaboratoryValidator.validateLaboratoryRegistration(
        idTreatmentDetail,
        value,
        isLaboratoryService,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Error)
    assertEquals(
        "Debe ingresar un valor para el resultado",
        (result as LaboratoryValidator.ValidationResult.Error).message
    )
}
```

#### **Test 2: Conversión a Mayúsculas**
```kotlin
@Test
fun `insert laboratory result - should convert value to uppercase`() {
    // Arrange
    val dbHelper = DatabaseHelper(ApplicationProvider.getApplicationContext())
    val repository = LaboratoryRepository(dbHelper)
    val result = LaboratoryResult(
        idTreatmentDetails = 1,
        value = "glucosa 95 mg/dl",
        status = "ACTIVE"
    )

    // Act
    val insertedId = repository.insertLaboratoryResult(result)

    // Assert
    assertTrue(insertedId > 0)

    // Verificar que se almacenó en mayúsculas
    val db = dbHelper.readableDatabase
    val cursor = db.query(
        "LABORATORY_RESULT",
        arrayOf("value"),
        "id = ?",
        arrayOf(insertedId.toString()),
        null,
        null,
        null
    )

    assertTrue(cursor.moveToFirst())
    assertEquals("GLUCOSA 95 MG/DL", cursor.getString(0))
    cursor.close()
}
```

#### **Test 3: Validación de Recomendaciones**
```kotlin
@Test
fun `validate recomendation - should fail when exceeds 100 characters`() {
    // Arrange
    val recomendation = "A".repeat(101)
    val labResultStatus = "ACTIVE"
    val appointmentStatus = "INPROGRESS"

    // Act
    val result = LaboratoryValidator.validateRecomendationRegistration(
        recomendation,
        labResultStatus,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Error)
    assertEquals(
        "La recomendación no puede superar 100 caracteres",
        (result as LaboratoryValidator.ValidationResult.Error).message
    )
}

@Test
fun `validate recomendation - should fail when lab result is inactive`() {
    // Arrange
    val recomendation = "REPETIR EXAMEN EN 3 MESES"
    val labResultStatus = "INACTIVE"
    val appointmentStatus = "INPROGRESS"

    // Act
    val result = LaboratoryValidator.validateRecomendationRegistration(
        recomendation,
        labResultStatus,
        appointmentStatus
    )

    // Assert
    assertTrue(result is LaboratoryValidator.ValidationResult.Error)
    assertEquals(
        "Solo se pueden agregar recomendaciones a resultados activos",
        (result as LaboratoryValidator.ValidationResult.Error).message
    )
}
```

---

### 6.2 Pruebas de Integración

#### **Test 4: Flujo Completo de Registro**
```kotlin
@Test
fun `complete flow - register laboratory result with recomendation`() {
    // Arrange
    val dbHelper = DatabaseHelper(ApplicationProvider.getApplicationContext())
    val repository = LaboratoryRepository(dbHelper)

    // 1. Registrar resultado
    val result = LaboratoryResult(
        idTreatmentDetails = 1,
        value = "HEMOGLOBINA 14.5 G/DL",
        status = "ACTIVE"
    )

    // Act
    val resultId = repository.insertLaboratoryResult(result)

    // Assert resultado registrado
    assertTrue(resultId > 0)

    // 2. Registrar recomendación
    val recomendation = LaboratoryRecomendation(
        idLaboratoryResult = resultId.toInt(),
        recomendation = "VALORES DENTRO DEL RANGO NORMAL"
    )

    // Act
    val recomendationId = repository.insertRecomendation(recomendation)

    // Assert recomendación registrada
    assertTrue(recomendationId > 0)

    // 3. Consultar historial completo
    // (Se asume que existe un paciente con documento "123456")
    val history = repository.getLaboratoryResultsByPatientDocument("123456")

    // Assert historial contiene el resultado con su recomendación
    assertTrue(history.isNotEmpty())
    val registeredResult = history.find { it.id == resultId.toInt() }
    assertNotNull(registeredResult)
    assertTrue(registeredResult!!.recomendations.isNotEmpty())
    assertEquals(
        "VALORES DENTRO DEL RANGO NORMAL",
        registeredResult.recomendations[0].recomendation
    )
}
```

#### **Test 5: Actualización de Resultado**
```kotlin
@Test
fun `update laboratory result - should change value and keep uppercase`() {
    // Arrange
    val dbHelper = DatabaseHelper(ApplicationProvider.getApplicationContext())
    val repository = LaboratoryRepository(dbHelper)

    // 1. Registrar resultado inicial
    val result = LaboratoryResult(
        idTreatmentDetails = 1,
        value = "GLUCOSA 90 MG/DL",
        status = "ACTIVE"
    )
    val resultId = repository.insertLaboratoryResult(result)

    // Act - Actualizar resultado
    val newValue = "glucosa 95 mg/dl (corregido)"
    val updatedRows = repository.updateLaboratoryResult(resultId.toInt(), newValue)

    // Assert
    assertEquals(1, updatedRows)

    // Verificar que se actualizó y está en mayúsculas
    val db = dbHelper.readableDatabase
    val cursor = db.query(
        "LABORATORY_RESULT",
        arrayOf("value"),
        "id = ?",
        arrayOf(resultId.toString()),
        null,
        null,
        null
    )

    assertTrue(cursor.moveToFirst())
    assertEquals("GLUCOSA 95 MG/DL (CORREGIDO)", cursor.getString(0))
    cursor.close()
}
```

#### **Test 6: Inactivación de Resultado**
```kotlin
@Test
fun `inactivate laboratory result - should change status to INACTIVE`() {
    // Arrange
    val dbHelper = DatabaseHelper(ApplicationProvider.getApplicationContext())
    val repository = LaboratoryRepository(dbHelper)

    // 1. Registrar resultado
    val result = LaboratoryResult(
        idTreatmentDetails = 1,
        value = "HEMOGLOBINA 14.5 G/DL",
        status = "ACTIVE"
    )
    val resultId = repository.insertLaboratoryResult(result)

    // Act - Inactivar resultado
    val updatedRows = repository.inactivateLaboratoryResult(resultId.toInt())

    // Assert
    assertEquals(1, updatedRows)

    // Verificar que el estado cambió a INACTIVE
    val db = dbHelper.readableDatabase
    val cursor = db.query(
        "LABORATORY_RESULT",
        arrayOf("status"),
        "id = ?",
        arrayOf(resultId.toString()),
        null,
        null,
        null
    )

    assertTrue(cursor.moveToFirst())
    assertEquals("INACTIVE", cursor.getString(0))
    cursor.close()
}
```

---

### 6.3 Pruebas de UI (Instrumentadas)

#### **Test 7: Flujo de Búsqueda de Paciente**
```kotlin
@Test
fun testSearchPatient_Success() {
    // Arrange
    val scenario = ActivityScenario.launch(LaboratorySearchActivity::class.java)

    // Act
    onView(withId(R.id.editTextDocument))
        .perform(typeText("123456"), closeSoftKeyboard())

    onView(withId(R.id.btnSearchPatient))
        .perform(click())

    // Wait for data load
    Thread.sleep(1000)

    // Assert
    onView(withId(R.id.cardPatientInfo))
        .check(matches(isDisplayed()))

    onView(withId(R.id.textPatientName))
        .check(matches(not(withText(""))))

    onView(withId(R.id.btnViewHistory))
        .check(matches(isDisplayed()))

    scenario.close()
}

@Test
fun testSearchPatient_NotFound() {
    // Arrange
    val scenario = ActivityScenario.launch(LaboratorySearchActivity::class.java)

    // Act
    onView(withId(R.id.editTextDocument))
        .perform(typeText("999999"), closeSoftKeyboard())

    onView(withId(R.id.btnSearchPatient))
        .perform(click())

    // Wait for data load
    Thread.sleep(1000)

    // Assert
    onView(withText("Paciente no encontrado"))
        .inRoot(ToastMatcher())
        .check(matches(isDisplayed()))

    scenario.close()
}
```

#### **Test 8: Flujo de Registro de Resultado**
```kotlin
@Test
fun testRegisterLaboratoryResult_Success() {
    // Arrange
    val scenario = ActivityScenario.launch(LaboratoryRegisterActivity::class.java)

    // Act - Seleccionar cita
    onView(withId(R.id.spinnerAttention))
        .perform(click())

    onData(anything())
        .atPosition(0)
        .perform(click())

    // Wait for treatment details to load
    Thread.sleep(500)

    // Verificar que el paso 2 es visible
    onView(withId(R.id.cardStep2))
        .check(matches(isDisplayed()))

    // Seleccionar examen de laboratorio
    onView(withId(R.id.spinnerTreatmentDetail))
        .perform(click())

    onData(anything())
        .atPosition(0)
        .perform(click())

    // Wait for step 3 to appear
    Thread.sleep(500)

    // Verificar que el paso 3 es visible
    onView(withId(R.id.cardStep3))
        .check(matches(isDisplayed()))

    // Ingresar valor del resultado
    onView(withId(R.id.editTextResultValue))
        .perform(typeText("glucosa 95 mg/dl"), closeSoftKeyboard())

    // Registrar
    onView(withId(R.id.btnRegister))
        .perform(click())

    // Wait for registration
    Thread.sleep(1000)

    // Assert
    onView(withText("Resultado registrado exitosamente"))
        .inRoot(ToastMatcher())
        .check(matches(isDisplayed()))

    scenario.close()
}
```

#### **Test 9: Validación de Campos Obligatorios**
```kotlin
@Test
fun testRegisterLaboratoryResult_EmptyValue_ShowsError() {
    // Arrange
    val scenario = ActivityScenario.launch(LaboratoryRegisterActivity::class.java)

    // Configurar datos previos (cita y tratamiento seleccionados)
    // ... (código de configuración)

    // Act - Intentar registrar sin valor
    onView(withId(R.id.editTextResultValue))
        .perform(typeText(""), closeSoftKeyboard())

    onView(withId(R.id.btnRegister))
        .perform(click())

    // Assert
    onView(withText("Debe ingresar un valor para el resultado"))
        .inRoot(ToastMatcher())
        .check(matches(isDisplayed()))

    scenario.close()
}
```

#### **Test 10: Flujo de Visualización de Historial**
```kotlin
@Test
fun testViewLaboratoryHistory_DisplaysResults() {
    // Arrange
    val intent = Intent(ApplicationProvider.getApplicationContext(), LaboratoryHistoryActivity::class.java)
    intent.putExtra("PATIENT_DOCUMENT", "123456")
    val scenario = ActivityScenario.launch<LaboratoryHistoryActivity>(intent)

    // Wait for data load
    Thread.sleep(1000)

    // Assert
    onView(withId(R.id.recyclerViewResults))
        .check(matches(isDisplayed()))

    // Verificar que hay al menos un resultado
    onView(withId(R.id.recyclerViewResults))
        .check(matches(hasMinimumChildCount(1)))

    scenario.close()
}
```

---

## 7. PLAN DE IMPLEMENTACIÓN

### 7.1 Fases del Desarrollo

#### **Fase 1: Configuración Inicial (Duración: 1 día)**
- [x] Configurar estructura del proyecto
- [x] Crear paquetes según arquitectura MVVM
- [x] Definir dependencias en `build.gradle`
- [x] Configurar paleta de colores en `colors.xml`
- [x] Crear recursos drawable base

**Entregables:**
- Estructura de carpetas completa
- Configuración de Gradle
- Recursos de diseño base

---

#### **Fase 2: Capa de Datos (Duración: 2 días)**
- [ ] Implementar `DatabaseHelper.kt`
- [ ] Crear tablas `LABORATORY_RESULT` y `LABORATORY_RECOMENDATION`
- [ ] Implementar modelos de datos
- [ ] Implementar `LaboratoryRepository.kt`
- [ ] Escribir pruebas unitarias para el repositorio

**Entregables:**
- Base de datos SQLite funcional
- Repositorio completo con CRUD
- Tests unitarios del repositorio (cobertura > 80%)

---

#### **Fase 3: Capa de Dominio (Duración: 1.5 días)**
- [ ] Implementar `LaboratoryValidator.kt`
- [ ] Implementar casos de uso:
  - `RegisterLaboratoryResultUseCase`
  - `UpdateLaboratoryResultUseCase`
  - `InactivateLaboratoryResultUseCase`
  - `GetLaboratoryHistoryUseCase`
  - `RegisterRecomendationUseCase`
- [ ] Escribir pruebas unitarias para validadores y casos de uso

**Entregables:**
- Validadores completos
- Casos de uso implementados
- Tests unitarios (cobertura > 85%)

---

#### **Fase 4: Capa de Presentación - ViewModel (Duración: 1 día)**
- [ ] Implementar `LaboratoryViewModel.kt`
- [ ] Configurar LiveData y StateFlow
- [ ] Gestionar estados de carga y errores
- [ ] Escribir pruebas unitarias para el ViewModel

**Entregables:**
- ViewModel completo
- Gestión de estados reactiva
- Tests unitarios del ViewModel

---

#### **Fase 5: Interfaz de Usuario (Duración: 3 días)**

**Día 1:**
- [ ] Implementar `LaboratorySearchActivity`
- [ ] Implementar `activity_laboratory_search.xml`
- [ ] Configurar búsqueda de pacientes

**Día 2:**
- [ ] Implementar `LaboratoryHistoryActivity`
- [ ] Implementar `activity_laboratory_history.xml`
- [ ] Crear adaptador `LaboratoryResultAdapter`
- [ ] Implementar `item_laboratory_result.xml`
- [ ] Configurar filtros de historial

**Día 3:**
- [ ] Implementar `LaboratoryRegisterActivity`
- [ ] Implementar `activity_laboratory_register.xml`
- [ ] Implementar `LaboratoryDetailActivity`
- [ ] Implementar `activity_laboratory_detail.xml`
- [ ] Crear adaptador `RecomendationAdapter`
- [ ] Implementar `item_recomendation.xml`

**Entregables:**
- 4 Activities completamente funcionales
- Layouts XML con paleta de colores especificada
- Navegación entre pantallas
- Adaptadores para RecyclerView

---

#### **Fase 6: Integración y Testing (Duración: 2 días)**

**Día 1:**
- [ ] Integrar todas las capas
- [ ] Realizar pruebas de integración
- [ ] Implementar tests instrumentados (UI)
- [ ] Corregir bugs encontrados

**Día 2:**
- [ ] Realizar pruebas de flujos completos
- [ ] Validar todos los requisitos funcionales
- [ ] Optimizar rendimiento
- [ ] Documentar código

**Entregables:**
- Aplicación completamente integrada
- 10 escenarios de prueba documentados y ejecutados
- Reporte de bugs corregidos
- Código documentado

---

#### **Fase 7: Refinamiento y Documentación (Duración: 1.5 días)**
- [ ] Optimizar consultas SQL
- [ ] Mejorar UX/UI según feedback
- [ ] Completar documentación técnica
- [ ] Preparar presentación
- [ ] Generar APK release

**Entregables:**
- Aplicación optimizada
- Documentación técnica completa
- APK release firmado
- Presentación para sustentación

---

### 7.2 Cronograma Detallado

| Fase | Tarea | Duración | Fecha Inicio | Fecha Fin |
|------|-------|----------|--------------|-----------|
| 1 | Configuración Inicial | 1 día | 16/11/2025 | 16/11/2025 |
| 2 | Capa de Datos | 2 días | 17/11/2025 | 18/11/2025 |
| 3 | Capa de Dominio | 1.5 días | 19/11/2025 | 20/11/2025 |
| 4 | Capa de Presentación - ViewModel | 1 día | 21/11/2025 | 21/11/2025 |
| 5 | Interfaz de Usuario | 3 días | 22/11/2025 | 24/11/2025 |
| 6 | Integración y Testing | 2 días | 25/11/2025 | 26/11/2025 |
| 7 | Refinamiento y Documentación | 1.5 días | 27/11/2025 | 28/11/2025 |

**Total: 12 días hábiles**

---

### 7.3 Dependencias y Riesgos

#### **Dependencias Externas:**
1. **Módulo de Tratamiento** - Para obtener `TREATMENT_DETAILS`
2. **Módulo de Servicios** - Para validar `SERVICES_TYPE.laboratory = 'YES'`
3. **Módulo de Citas** - Para validar estados de `APPOINTMENT`
4. **Módulo de Emergencias** - Para validar estados de `EMERGENCY`
5. **Módulo de Pacientes** - Para búsqueda y visualización de datos

#### **Riesgos Identificados:**

| Riesgo | Probabilidad | Impacto | Mitigación |
|--------|--------------|---------|------------|
| Retraso en módulos dependientes | Media | Alto | Implementar datos mock para pruebas independientes |
| Problemas de rendimiento en consultas SQL complejas | Media | Medio | Optimizar queries con índices, realizar pruebas de carga |
| Cambios en requisitos | Baja | Medio | Mantener arquitectura modular y flexible |
| Bugs en producción | Media | Alto | Cobertura de tests > 80%, QA exhaustivo |

---

## 8. CONCLUSIONES Y RECOMENDACIONES

### 8.1 Conclusiones

1. **Arquitectura Sólida:** La propuesta utiliza el patrón MVVM que garantiza separación de responsabilidades, facilitando el mantenimiento y las pruebas.

2. **Validaciones Robustas:** El módulo implementa validaciones en múltiples capas (UI, Dominio, Datos) garantizando la integridad de la información.

3. **Experiencia de Usuario:** La interfaz sigue los principios de Material Design y la paleta de colores especificada, ofreciendo una experiencia consistente y profesional.

4. **Trazabilidad:** Cada resultado de laboratorio mantiene su historial completo, incluyendo recomendaciones clínicas, lo que permite un seguimiento detallado.

5. **Cumplimiento de Requisitos:** La solución cumple al 100% con los requisitos funcionales especificados en el enunciado del proyecto.

---

### 8.2 Recomendaciones

#### **A Corto Plazo:**

1. **Auditoría de Cambios:** Implementar campos adicionales para registrar quién y cuándo modificó cada registro:
```kotlin
data class LaboratoryResult(
    val id: Int = 0,
    val idTreatmentDetails: Int,
    val value: String,
    val status: String = "ACTIVE",
    // Campos de auditoría
    val createdBy: Int? = null,        // id del doctor que creó
    val createdAt: String? = null,     // timestamp de creación
    val updatedBy: Int? = null,        // id del doctor que actualizó
    val updatedAt: String? = null      // timestamp de última actualización
)
```

2. **Cache de Datos:** Implementar una capa de cache para mejorar el rendimiento:
```kotlin
object LaboratoryCache {
    private val resultsCache = mutableMapOf<String, List<LaboratoryResultDetail>>()

    fun getResults(patientDocument: String): List<LaboratoryResultDetail>? {
        return resultsCache[patientDocument]
    }

    fun putResults(patientDocument: String, results: List<LaboratoryResultDetail>) {
        resultsCache[patientDocument] = results
    }

    fun invalidate(patientDocument: String) {
        resultsCache.remove(patientDocument)
    }
}
```

3. **Manejo Offline:** Implementar sincronización para trabajar sin conexión (si se migra a arquitectura cliente-servidor en el futuro).

---

#### **A Mediano Plazo:**

1. **Reportes PDF:** Agregar funcionalidad para generar reportes PDF de los resultados de laboratorio para imprimir o compartir.

2. **Gráficas de Evolución:** Implementar visualización gráfica de resultados en el tiempo para seguimiento de parámetros clave:
```kotlin
// Ejemplo: Evolución de glucosa en el tiempo
data class LabResultTimeSeries(
    val date: String,
    val value: Double
)

fun getGlucoseEvolution(patientDocument: String): List<LabResultTimeSeries> {
    // Consultar resultados de glucosa en el tiempo
    // Convertir valores a Double para graficar
}
```

3. **Notificaciones:** Implementar sistema de notificaciones para:
   - Alertar cuando un resultado requiere atención urgente
   - Recordar exámenes de seguimiento pendientes

4. **Integración con Dispositivos:** Permitir importación directa de resultados desde dispositivos de laboratorio (mediante archivos CSV, HL7, etc.).

---

#### **A Largo Plazo:**

1. **Machine Learning:** Implementar modelos de ML para:
   - Detección de anomalías en resultados
   - Predicción de tendencias
   - Sugerencias automáticas de recomendaciones

2. **Interoperabilidad:** Adoptar estándares internacionales como FHIR (Fast Healthcare Interoperability Resources) para intercambio de datos.

3. **Telemedicina:** Integrar con plataformas de telemedicina para que los pacientes puedan consultar sus resultados de forma remota.

---

### 8.3 Consideraciones de Seguridad

1. **Encriptación de Datos:** Considerar encriptar información sensible en SQLite usando SQLCipher:
```kotlin
// Ejemplo de configuración con SQLCipher
val passphrase: ByteArray = SQLiteDatabase.getBytes("health_track_secret_key".toCharArray())
val database = SQLiteDatabase.openOrCreateDatabase(databaseFile, passphrase, null)
```

2. **Control de Acceso:** Implementar control de acceso basado en roles (RBAC) para restringir operaciones según el tipo de usuario.

3. **Registro de Accesos:** Mantener un log de accesos a información sensible para auditoría.

---

### 8.4 Métricas de Éxito

Para evaluar el éxito del módulo de laboratorio, se proponen las siguientes métricas:

1. **Cobertura de Pruebas:** Mínimo 85% de cobertura en pruebas unitarias y de integración
2. **Tiempo de Carga:** Historial de laboratorio debe cargar en < 2 segundos
3. **Tasa de Errores:** < 1% de operaciones fallidas en producción
4. **Usabilidad:** Satisfacción del usuario > 4.5/5 en encuestas
5. **Adopción:** 100% de los resultados de laboratorio registrados en el sistema

---

## ANEXOS

### Anexo A: Scripts SQL Completos

#### **Creación de Tablas**
```sql
-- Tabla LABORATORY_RESULT
CREATE TABLE LABORATORY_RESULT (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_treatment_details INTEGER NOT NULL,
    value TEXT(50) NOT NULL,
    status TEXT(10) NOT NULL DEFAULT 'ACTIVE',

    FOREIGN KEY (id_treatment_details) REFERENCES TREATMENT_DETAILS(id),
    CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- Índices para mejorar rendimiento
CREATE INDEX idx_lab_result_treatment ON LABORATORY_RESULT(id_treatment_details);
CREATE INDEX idx_lab_result_status ON LABORATORY_RESULT(status);

-- Tabla LABORATORY_RECOMENDATION
CREATE TABLE LABORATORY_RECOMENDATION (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_laboratory_result INTEGER NOT NULL,
    recomendation TEXT(100) NOT NULL,

    FOREIGN KEY (id_laboratory_result) REFERENCES LABORATORY_RESULT(id)
);

-- Índice para mejorar rendimiento
CREATE INDEX idx_lab_recom_result ON LABORATORY_RECOMENDATION(id_laboratory_result);
```

#### **Consultas de Ejemplo**
```sql
-- Obtener historial completo de un paciente por documento
SELECT
    lr.id,
    lr.id_treatment_details,
    lr.value,
    lr.status,
    a.date as appointment_date,
    p.first_name || ' ' || p.last_name as patient_name,
    p.document as patient_document,
    st.name as service_name,
    tc.name as component_name
FROM LABORATORY_RESULT lr
INNER JOIN TREATMENT_DETAILS td ON lr.id_treatment_details = td.id
INNER JOIN TREATMENT_COMPONENT tc ON td.id_treatment_component = tc.id
INNER JOIN SERVICES_TYPE st ON tc.id_services_type = st.id
INNER JOIN TREATMENT t ON td.id_treatment = t.id
LEFT JOIN APPOINTMENT a ON t.id_appointment = a.id
INNER JOIN PATIENT p ON a.id_patient = p.id
WHERE p.document = '123456'
AND st.laboratory = 'YES'
ORDER BY a.date DESC;

-- Obtener recomendaciones de un resultado específico
SELECT
    id,
    id_laboratory_result,
    recomendation
FROM LABORATORY_RECOMENDATION
WHERE id_laboratory_result = 1
ORDER BY id ASC;

-- Validar si un tratamiento corresponde a laboratorio
SELECT st.laboratory
FROM TREATMENT_DETAILS td
INNER JOIN TREATMENT_COMPONENT tc ON td.id_treatment_component = tc.id
INNER JOIN SERVICES_TYPE st ON tc.id_services_type = st.id
WHERE td.id = 1;

-- Obtener estado actual de una cita
SELECT ast.status
FROM TREATMENT_DETAILS td
INNER JOIN TREATMENT t ON td.id_treatment = t.id
LEFT JOIN APPOINTMENT a ON t.id_appointment = a.id
LEFT JOIN APPOINTMENT_STATUS ast ON a.id = ast.id_appointment
WHERE td.id = 1
ORDER BY ast.id DESC
LIMIT 1;
```

---

### Anexo B: Dependencias en build.gradle

```gradle
dependencies {
    // Core Android
    implementation 'androidx.core:core-ktx:1.12.0'
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'

    // Lifecycle & ViewModel
    implementation 'androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-livedata-ktx:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.7.0'

    // Coroutines
    implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'

    // RecyclerView
    implementation 'androidx.recyclerview:recyclerview:1.3.2'

    // CardView
    implementation 'androidx.cardview:cardview:1.0.0'

    // Testing
    testImplementation 'junit:junit:4.13.2'
    testImplementation 'org.mockito:mockito-core:5.8.0'
    testImplementation 'org.mockito.kotlin:mockito-kotlin:5.2.1'
    testImplementation 'androidx.arch.core:core-testing:2.2.0'
    testImplementation 'org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3'

    // Android Testing
    androidTestImplementation 'androidx.test.ext:junit:1.1.5'
    androidTestImplementation 'androidx.test.espresso:espresso-core:3.5.1'
    androidTestImplementation 'androidx.test:runner:1.5.2'
    androidTestImplementation 'androidx.test:rules:1.5.0'

    // Optional: SQLCipher for database encryption
    // implementation 'net.zetetic:android-database-sqlcipher:4.5.4'
}
```

---

### Anexo C: Glosario de Términos

| Término | Definición |
|---------|------------|
| **ACTIVE** | Estado que indica que un registro está disponible y visible en el sistema |
| **INACTIVE** | Estado que indica que un registro fue eliminado lógicamente (soft delete) |
| **Eliminación Lógica** | Cambio del estado de un registro a INACTIVE sin borrarlo físicamente de la base de datos |
| **Detalle de Tratamiento** | Componente específico de un servicio médico brindado al paciente |
| **Servicio de Laboratorio** | Servicio médico con el campo `laboratory = 'YES'` en la tabla SERVICES_TYPE |
| **Recomendación Clínica** | Indicación médica asociada a un resultado de laboratorio |
| **ViewModel** | Componente de la arquitectura MVVM que gestiona la lógica de presentación y el estado de la UI |
| **Repository** | Patrón de diseño que abstrae el acceso a datos |
| **Use Case** | Caso de uso que encapsula una única funcionalidad del sistema |

---

## FIRMAS Y APROBACIONES

**Elaborado por:**
ORTIZ GONZÁLEZ CAMILO ANDRES
Estudiante - Ingeniería de Sistemas
Universidad de Boyacá

**Fecha:** 24 de noviembre de 2025

---

**FIN DEL DOCUMENTO**

---

*Este documento constituye la propuesta de solución completa para el módulo de LABORATORIO del sistema HEALTH TRACK. Contiene el diseño arquitectónico, modelos de datos, requisitos funcionales, interfaces de usuario, plan de implementación y escenarios de prueba necesarios para el desarrollo exitoso del módulo.*
