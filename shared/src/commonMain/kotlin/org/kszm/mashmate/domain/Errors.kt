package org.kszm.mashmate.domain

/** Every error the backend reports on purpose. Typed, so the UI can word and translate it. */
sealed class MashMateException(message: String) : Exception(message)

class ValidationException(val errors: List<ValidationError>) :
    MashMateException("Validation failed: $errors")

enum class EntityKind { YEAR, BARREL, SAMPLE }

class NotFoundException(val kind: EntityKind, val id: String) :
    MashMateException("$kind not found: $id")

class DuplicateYearException(val value: Int) :
    MashMateException("Year already exists: $value")

class DuplicateBarrelNameException(val yearId: String, val name: String) :
    MashMateException("Barrel name already used in the year: $name")
