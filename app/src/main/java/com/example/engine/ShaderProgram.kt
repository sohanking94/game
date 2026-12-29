package com.example.engine

import android.opengl.GLES20

/**
 * PBR-inspired OpenGL ES 2.0 shader program with:
 * - Dynamic directional sun lighting & hemisphere sky/ground ambient bounce
 * - Blinn-Phong specular highlights for glossy car bodies & glass skyscrapers
 * - Atmospheric exponential distance fog synchronized to sky/weather
 * - Optional emissive tint for headlights, lamps, windows at night, and mission beacons
 */
class ShaderProgram {
    val programId: Int
    val uMvp: Int
    val uModel: Int
    val uSunDir: Int
    val uSunColor: Int
    val uSkyAmbient: Int
    val uGroundAmbient: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uCameraPos: Int
    val uSpecular: Int
    val uEmissive: Int
    val uTint: Int
    val aPosition: Int
    val aNormal: Int
    val aColor: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
            val status = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(prog)
                GLES20.glDeleteProgram(prog)
                throw RuntimeException("Shader link failed: $log")
            }
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
        uSkyAmbient = GLES20.glGetUniformLocation(programId, "uSkyAmbient")
        uGroundAmbient = GLES20.glGetUniformLocation(programId, "uGroundAmbient")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uSpecular = GLES20.glGetUniformLocation(programId, "uSpecular")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
    }

    fun use() = GLES20.glUseProgram(programId)

    fun bindMesh(mesh: GlMesh) {
        val stride = 40 // 10 floats * 4 bytes
        mesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)

        mesh.buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)

        mesh.buffer.position(6)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, mesh.buffer)
    }

    fun draw(mesh: GlMesh, mvp: FloatArray, model: FloatArray, specular: Float = 0.12f, emissive: Float = 0f, tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f, tintA: Float = 1f) {
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform1f(uSpecular, specular)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform4f(uTint, tintR, tintG, tintB, tintA)
        bindMesh(mesh)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec4 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec4 vColor;
            void main() {
                vec4 worldPos = uModel * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform float uSpecular;
            uniform float uEmissive;
            uniform vec4 uTint;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec4 vColor;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 baseColor = vColor.rgb * uTint.rgb;
                float alpha = vColor.a * uTint.a;

                float ndl = max(dot(n, normalize(uSunDir)), 0.0);
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi);

                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfVec = normalize(normalize(uSunDir) + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0), 28.0) * uSpecular;

                vec3 lit = baseColor * (ambient + uSunColor * ndl) + uSunColor * spec;
                lit = mix(lit, baseColor * 1.15, uEmissive);

                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.65)), 0.0, 1.0);
                vec3 finalRgb = mix(lit, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, alpha);
            }
        """
    }
}
