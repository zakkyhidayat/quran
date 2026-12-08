package io.zakkyhidayat.quran.reader

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi

/**
 * Gulungan kertas untuk membalik halaman (AGSL, API 33+).
 *
 * Sumbu gulungan (axis) berada di titik awal sentuhan lalu bergerak ke tulang buku. Bagian halaman di luar sumbu
 * terangkat dan tergulung ke arah tulang dengan jari-jari [radius]; bagian sebelum sumbu tetap datar. Koordinat X diukur
 * dari tulang buku (kalau [mirror] aktif, tulang ada di kanan layer).
 */
@RequiresApi(33)
internal class PageRoll {
    private val shader = RuntimeShader(SOURCE)
    val effect: RenderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")

    /**
     * Lapisan berisi seluruh spread. [spine] adalah tulang buku (px dari kiri layer), [pageW] lebar satu halaman, [axis]
     * jarak sumbu gulungan dari tulang, [radius] jari-jari gulungan. Halaman yang dibalik ada di kanan tulang (maju)
     * atau kiri tulang ([mirror]); gulungan boleh keluar ke sisi halaman yang lain.
     */
    fun set(width: Float, height: Float, spine: Float, pageW: Float, axis: Float, radius: Float, mirror: Boolean) {
        shader.setFloatUniform("size", width, height)
        shader.setFloatUniform("spine", spine)
        shader.setFloatUniform("pageW", pageW)
        shader.setFloatUniform("axis", axis)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("mirror", if (mirror) 1f else 0f)
    }

    private companion object {
        const val SOURCE = """
            uniform shader content;
            uniform float2 size;
            uniform float spine;
            uniform float pageW;
            uniform float axis;
            uniform float radius;
            uniform float mirror;

            half4 main(float2 coord) {
                float s = mirror > 0.5 ? -1.0 : 1.0;
                float u = s * (coord.x - spine);           // jarak dari tulang, positif ke arah halaman yang dibalik
                if (u > axis + 0.5) {
                    return half4(0.0);                     // di luar sumbu: kertas sudah terangkat
                }
                float dist = axis - u;
                float srcU = u;
                float shade = 1.0;
                if (dist > 0.0 && dist <= radius) {
                    float th = asin(clamp(dist / radius, 0.0, 1.0));
                    srcU = axis + radius * th;             // bagian yang tergulung
                    shade = 0.45 + 0.55 * cos(th);
                } else if (u < 0.0) {
                    return half4(0.0);                     // sisi lain tulang: hanya kertas yang tergulung yang tampak
                }
                if (srcU < 0.0 || srcU > pageW) {
                    return half4(0.0);
                }
                half4 c = content.eval(float2(spine + s * srcU, coord.y));
                return half4(c.rgb * half(shade), c.a);
            }
        """
    }
}
