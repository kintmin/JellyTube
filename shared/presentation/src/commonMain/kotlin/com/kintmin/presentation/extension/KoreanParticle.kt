package com.kintmin.presentation.extension

private const val FINAL_CONSONANT_COUNT = 28
private const val RIEUL = 8

fun String.withObjectParticle(): String = this + if (hasFinalConsonant) "을" else "를"

fun String.withAndParticle(): String = this + if (hasFinalConsonant) "과" else "와"

fun String.withDirectionParticle(): String = this + if (hasFinalConsonant && finalConsonant != RIEUL) "으로" else "로"

/** 샵과 플랫은 받침이 있는 이름으로 읽는다. 로마 숫자는 뒤에 '도' 를 붙여 읽어 받침이 없다. */
private val String.hasFinalConsonant: Boolean get() = lastRead in "♯♭" || finalConsonant != 0

/** 따옴표로 묶은 이름은 그 안의 마지막 글자로 읽는다. */
private val String.lastRead: Char get() = last { it != '\'' }

/** 마지막 한글의 받침이 자모에서 몇 번째인지. 받침이 없거나 한글이 아니면 0 이다. */
private val String.finalConsonant: Int get() = lastRead.takeIf { it in '가'..'힣' }?.let { (it - '가') % FINAL_CONSONANT_COUNT } ?: 0
