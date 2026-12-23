package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.data.local.entity.PhotoPose
import java.io.File
import java.io.IOException
import java.time.LocalDate

/** The angles a progress photo is taken from, and the poses stored for each (TOM-113). */
enum class PhotoAngle(val poses: Set<PhotoPose>) {
    Front(setOf(PhotoPose.FRONT)),
    Side(setOf(PhotoPose.LEFT_SIDE, PhotoPose.RIGHT_SIDE)),
    Back(setOf(PhotoPose.BACK)),
    ;

    /** The pose a new photo of this angle is stored with. */
    val pose: PhotoPose get() = poses.first()

    companion object {
        fun of(pose: PhotoPose): PhotoAngle = entries.first { pose in it.poses }
    }
}

/** A progress photo as Peak keeps it. [file] is null when the picture isn't on this phone. */
data class StoredPhoto(
    val id: Long,
    val date: LocalDate,
    val angle: PhotoAngle,
    val file: File?,
)

/** The chosen file isn't a picture Peak can read; trying it again won't help. */
class UnreadablePhotoException(cause: Throwable) : IOException("The picture can't be read", cause)
