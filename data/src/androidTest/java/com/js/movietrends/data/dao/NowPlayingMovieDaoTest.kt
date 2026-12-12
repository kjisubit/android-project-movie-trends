package com.js.movietrends.data.dao

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.js.movietrends.data.database.MovieDb
import com.js.movietrends.data.database.dao.NowPlayingMovieDao
import com.js.movietrends.data.database.entity.NowPlayingMovieEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NowPlayingMovieDaoTest {

    private lateinit var db: MovieDb
    private lateinit var nowPlayingMovieDao: NowPlayingMovieDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MovieDb::class.java).build()
        nowPlayingMovieDao = db.nowPlayingMovieDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun addNowPlayingMovies_getNowPlayingMovies_returnsInsertedData() = runTest {
        val movies = listOf(
            NowPlayingMovieEntity(
                id = 1,
                title = "Movie A",
                overview = null,
                popularity = null,
                posterPath = null,
                voteAverage = null,
                voteCount = null
            ),
            NowPlayingMovieEntity(
                id = 2,
                title = "Movie B",
                overview = null,
                popularity = null,
                posterPath = null,
                voteAverage = null,
                voteCount = null
            ),
        )
        nowPlayingMovieDao.addNowPlayingMovies(movies)

        val result = nowPlayingMovieDao.getNowPlayingMovies().load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        )

        val page = result as PagingSource.LoadResult.Page
        assertEquals(2, page.data.size)
        assertEquals(1, page.data[0].id)
        assertEquals(2, page.data[1].id)
    }

    @Test
    fun addNowPlayingMovies_duplicatePk_replacesExisting() = runTest {
        // pk를 명시해야 REPLACE 전략이 동작 (pk = 0이면 auto-generate로 신규 row 생성)
        nowPlayingMovieDao.addNowPlayingMovies(
            listOf(
                NowPlayingMovieEntity(
                    pk = 1,
                    id = 1,
                    title = "Old Title",
                    overview = null,
                    popularity = null,
                    posterPath = null,
                    voteAverage = null,
                    voteCount = null
                )
            )
        )
        nowPlayingMovieDao.addNowPlayingMovies(
            listOf(
                NowPlayingMovieEntity(
                    pk = 1,
                    id = 1,
                    title = "New Title",
                    overview = null,
                    popularity = null,
                    posterPath = null,
                    voteAverage = null,
                    voteCount = null
                )
            )
        )

        val result = nowPlayingMovieDao.getMovie(1).first()
        assertEquals("New Title", result.title)
    }

    @Test
    fun deleteAllNowPlayingMovies_clearsTable() = runTest {
        nowPlayingMovieDao.addNowPlayingMovies(
            listOf(
                NowPlayingMovieEntity(
                    id = 1,
                    title = "Movie A",
                    overview = null,
                    popularity = null,
                    posterPath = null,
                    voteAverage = null,
                    voteCount = null
                )
            )
        )
        nowPlayingMovieDao.deleteAllNowPlayingMovies()

        val result = nowPlayingMovieDao.getNowPlayingMovies().load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        )

        val page = result as PagingSource.LoadResult.Page
        assertEquals(0, page.data.size)
    }

    @Test
    fun getMovie_returnsCorrectMovieById() = runTest {
        nowPlayingMovieDao.addNowPlayingMovies(
            listOf(
                NowPlayingMovieEntity(
                    id = 1,
                    title = "Movie A",
                    overview = null,
                    popularity = null,
                    posterPath = null,
                    voteAverage = null,
                    voteCount = null
                ),
                NowPlayingMovieEntity(
                    id = 2,
                    title = "Movie B",
                    overview = null,
                    popularity = null,
                    posterPath = null,
                    voteAverage = null,
                    voteCount = null
                ),
            )
        )

        val result = nowPlayingMovieDao.getMovie(2).first()
        assertEquals(2, result.id)
        assertEquals("Movie B", result.title)
    }
}
