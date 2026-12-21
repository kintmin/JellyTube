package com.kintmin.data.remote.manana

/** 노래방 번호 검색을 덜어낸 출시 버전의 자리. 번호 저장소가 생성자로 받으므로 없으면 DI 가 터진다. 진입점이 닫혀 있어 불리지 않는다. */
internal object UnavailableKaraokeDataSource : KaraokeDataSource {
    override suspend fun searchBySongTitle(title: String): Result<List<KaraokeSongDto>> =
        Result.failure(UnsupportedOperationException())
}
