package com.js.movietrends.data.paging.remotemediator

import android.util.Log
import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.js.movietrends.data.database.entity.NowPlayingMovieEntity
import com.js.movietrends.data.database.entity.MovieRemoteKeyEntity
import com.js.movietrends.data.datasource.LocalDataSource
import com.js.movietrends.data.datasource.RemoteDataSource
import kotlinx.coroutines.CancellationException

/**
 * [RemoteDataSource]에서 Now Playing 영화를 페이지 단위로 받아 [LocalDataSource]에 저장
 * UI에 보여줄 데이터는 Room이 생성한 PagingSource가 DB에서 읽는다
 */
@OptIn(ExperimentalPagingApi::class)
class NowPlayingMovieMediator(
    private val remoteDataSource: RemoteDataSource,
    private val localDataSource: LocalDataSource,
) : RemoteMediator<Int, NowPlayingMovieEntity>() {

    companion object {
        private const val TAG = "NowPlayingMovieMediator"
    }

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, NowPlayingMovieEntity>,
    ): MediatorResult {
        return try {
            val page = when (loadType) {

                // 새로고침 시 첫 페이지 로드
                LoadType.REFRESH -> 1

                // PREPEND 미지원
                LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)

                // 마지막 아이템의 RemoteKey에 저장된 nextPage 확인
                // REFRESH -> PREPEND -> APPEND 순으로 호출되며 APPEND는 스크롤에 따라 반복 호출되는 구조
                // RemoteKey != null && nextPage == null -> 마지막 페이지 도달 -> endOfPaginationReached = true로 APPEND 차단
                LoadType.APPEND -> {
                    val remoteKeyEntity = getRemoteKeyEntityOfLastItem(state)
                    remoteKeyEntity?.nextPage
                        ?: return MediatorResult.Success(endOfPaginationReached = remoteKeyEntity != null)
                }
            }

            // page에 해당하는 영화를 API로 요청하고, 결과가 비었거나 마지막 페이지면 페이징 종료
            val response = remoteDataSource.getNowPlayingMovies(page)
            val endOfPagination =
                response.results.isNullOrEmpty() || response.page >= (response.totalPages ?: 1)

            // 응답에 영화가 있으면 로컬 DB에 저장
            if (!response.results.isNullOrEmpty()) {
                localDataSource.saveNowPlayingMovies(loadType, response)
            }

            MediatorResult.Success(endOfPaginationReached = endOfPagination)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load now playing movies", e)
            MediatorResult.Error(e)
        }
    }

    private suspend fun getRemoteKeyEntityOfLastItem(state: PagingState<Int, NowPlayingMovieEntity>): MovieRemoteKeyEntity? {
        val lastPageWithData = state.pages.lastOrNull { it.data.isNotEmpty() }
        val lastMovie = lastPageWithData?.data?.lastOrNull()
        val movieId = lastMovie?.id ?: return null
        return localDataSource.getMovieRemoteKeys(movieId)
    }
}