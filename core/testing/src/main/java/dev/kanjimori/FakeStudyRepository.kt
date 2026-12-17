package dev.kanjimori

class FakeStudyRepository(var saved: StudyState) : StudyRepository {
    var writes = 0
    override suspend fun load() = saved
    override suspend fun save(progress: Progress) {
        writes++
        saved = saved.copy(progress = progress)
    }
    override suspend fun selectTab(tab: Int) { saved = saved.copy(tab = tab) }
}
