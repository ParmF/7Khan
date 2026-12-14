package com.example.game.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder

object ShaderPrograms {

    fun compileProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    // 1. Shadow Depth Pass
    const val SHADOW_VS = """#version 300 es
        layout(location = 0) in vec3 aPos;
        uniform mat4 uLightMVP;
        void main() {
            gl_Position = uLightMVP * vec4(aPos, 1.0);
        }
    """

    const val SHADOW_FS = """#version 300 es
        precision mediump float;
        void main() { }
    """

    // 2. Atmospheric Sky Dome Shader (gradient + sun/moon glow + twinkling stars)
    const val SKY_VS = """#version 300 es
        layout(location = 0) in vec3 aPos;
        layout(location = 2) in vec2 aUv;
        uniform mat4 uMVP;
        out vec3 vDir;
        out vec2 vUv;
        void main() {
            vDir = normalize(aPos);
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SKY_FS = """#version 300 es
        precision highp float;
        in vec3 vDir;
        in vec2 vUv;
        uniform vec3 uSkyTop;
        uniform vec3 uSkyBottom;
        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform float uIsNight;
        uniform float uTime;
        out vec4 fragColor;

        float hash(vec3 p) {
            p = fract(p * 0.3183099 + 0.1);
            p *= 17.0;
            return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y * 0.85 + 0.15, 0.0, 1.0);
            vec3 sky = mix(uSkyBottom, uSkyTop, pow(h, 0.72));

            // Celestial Sun / Moon disc + atmospheric halo
            float sunDot = max(dot(d, normalize(uLightDir)), 0.0);
            float halo = pow(sunDot, 10.0) * 0.38 + pow(sunDot, 96.0) * 1.1;
            float disc = smoothstep(0.9965, 0.9985, sunDot) * 1.8;
            sky += uLightColor * (halo + disc);

            // Drifting volumetric cloud bands
            float cloud = sin(d.x * 5.0 + uTime * 0.05) * cos(d.z * 6.0 - uTime * 0.03);
            cloud = smoothstep(0.2, 0.9, cloud * 0.5 + 0.5) * smoothstep(0.05, 0.45, h) * (1.0 - h * 0.7);
            sky = mix(sky, mix(uSkyBottom, uLightColor, 0.35), cloud * 0.22);

            // Night stars
            if (uIsNight > 0.5 && d.y > 0.05) {
                float s = hash(floor(d * 190.0));
                if (s > 0.994) {
                    float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + s * 60.0);
                    sky += vec3(0.85, 0.90, 1.0) * twinkle * smoothstep(0.05, 0.35, d.y);
                }
            }

            fragColor = vec4(sky, 1.0);
        }
    """

    // 3. Main PBR + Normal Map + PCF Shadow + 4 Point Lights Shader
    const val PBR_VS = """#version 300 es
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUv;
        layout(location = 3) in vec3 aColor;
        layout(location = 4) in vec3 aMatInfo; // x=roughness, y=metallic, z=matId

        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform mat4 uLightVP;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vUv;
        out vec3 vColor;
        out vec3 vMatInfo;
        out vec4 vShadowCoord;

        void main() {
            vec4 worldPos = uModel * vec4(aPos, 1.0);
            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vUv = aUv;
            vColor = aColor;
            vMatInfo = aMatInfo;
            vShadowCoord = uLightVP * worldPos;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val PBR_FS = """#version 300 es
        precision highp float;

        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vUv;
        in vec3 vColor;
        in vec3 vMatInfo;
        in vec4 vShadowCoord;

        uniform sampler2D uTexTile;
        uniform sampler2D uTexStone;
        uniform sampler2D uTexStoneNorm;
        uniform sampler2D uTexTerrain;
        uniform sampler2D uTexTerrainNorm;
        uniform sampler2D uTexMetal;
        uniform sampler2D uTexCloth;
        uniform sampler2D uShadowMap;

        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uAmbient;
        uniform vec3 uSkyBottom;
        uniform vec3 uCamPos;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uRimEnabled;
        uniform float uShadowEnabled;
        uniform float uHitFlash;
        uniform float uEmissive;

        // Up to 4 dynamic flickering point lights (pos.xyz, radius in w)
        uniform vec4 uPointLightPos[4];
        uniform vec3 uPointLightCol[4];

        out vec4 fragColor;

        vec3 perturbNormal(vec3 N, vec3 pos, vec2 uv, vec3 mapN) {
            vec3 dp1 = dFdx(pos);
            vec3 dp2 = dFdy(pos);
            vec2 duv1 = dFdx(uv);
            vec2 duv2 = dFdy(uv);
            vec3 dp2perp = cross(dp2, N);
            vec3 dp1perp = cross(N, dp1);
            vec3 T = dp2perp * duv1.x + dp1perp * duv2.x;
            vec3 B = dp2perp * duv1.y + dp1perp * duv2.y;
            float m = max(dot(T, T), dot(B, B));
            if (m < 1e-5) return N;
            float invmax = inversesqrt(m);
            mat3 TBN = mat3(T * invmax, B * invmax, N);
            return normalize(TBN * (mapN * 2.0 - 1.0));
        }

        float computeShadow(vec4 sc, float ndotl) {
            if (uShadowEnabled < 0.5) return 1.0;
            vec3 proj = sc.xyz / sc.w;
            proj = proj * 0.5 + 0.5;
            if (proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0 || proj.z > 1.0) return 1.0;
            float bias = max(0.0045 * (1.0 - ndotl), 0.0014);
            float shadow = 0.0;
            vec2 texelSize = vec2(1.0 / 1024.0);
            for (int x = -1; x <= 1; x += 2) {
                for (int y = -1; y <= 1; y += 2) {
                    float pcfDepth = texture(uShadowMap, proj.xy + vec2(float(x), float(y)) * texelSize * 0.75).r;
                    shadow += (proj.z - bias) > pcfDepth ? 0.30 : 1.0;
                }
            }
            return shadow * 0.25;
        }

        void main() {
            float matId = vMatInfo.z;
            vec3 texAlbedo = vec3(1.0);
            vec3 N = normalize(vNormal);

            if (matId > 3.5) {
                texAlbedo = texture(uTexTile, vUv).rgb;
            } else if (matId > 2.5) {
                texAlbedo = texture(uTexCloth, vUv).rgb * vColor;
            } else if (matId > 1.5) {
                texAlbedo = texture(uTexMetal, vUv).rgb * vColor;
            } else if (matId > 0.5) {
                texAlbedo = texture(uTexTerrain, vUv).rgb * vColor;
                vec3 nm = texture(uTexTerrainNorm, vUv).xyz;
                N = perturbNormal(N, vWorldPos, vUv, nm);
            } else {
                texAlbedo = texture(uTexStone, vUv).rgb * vColor;
                vec3 nm = texture(uTexStoneNorm, vUv).xyz;
                N = perturbNormal(N, vWorldPos, vUv, nm);
            }

            float roughness = clamp(vMatInfo.x, 0.08, 1.0);
            float metallic = clamp(vMatInfo.y, 0.0, 1.0);

            vec3 L = normalize(uLightDir);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 H = normalize(L + V);

            float NdotL = max(dot(N, L), 0.0);
            float NdotV = max(dot(N, V), 0.001);
            float NdotH = max(dot(N, H), 0.0);

            // Schlick Fresnel + GGX-like microfacet lobe
            vec3 F0 = mix(vec3(0.04), texAlbedo, metallic);
            vec3 F = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 5.0);
            float shininess = mix(96.0, 8.0, roughness * roughness);
            float specNorm = (shininess + 2.0) / 8.0;
            vec3 spec = F * pow(NdotH, shininess) * specNorm * 0.25;

            vec3 kD = (1.0 - F) * (1.0 - metallic);
            float shadow = computeShadow(vShadowCoord, NdotL);

            // Hemisphere Sky/Ground IBL
            float hemi = N.y * 0.5 + 0.5;
            vec3 ibl = mix(uAmbient * 0.65, mix(uAmbient, uSkyBottom, 0.45), hemi);
            vec3 direct = (kD * texAlbedo + spec) * uLightColor * NdotL * shadow;
            vec3 color = texAlbedo * ibl + direct;

            // Dynamic Point Lights (Fire Altars, Campfires, Crystals, Fireballs)
            for (int i = 0; i < 4; ++i) {
                float rad = uPointLightPos[i].w;
                if (rad > 0.1) {
                    vec3 toL = uPointLightPos[i].xyz - vWorldPos;
                    float d = length(toL);
                    if (d < rad) {
                        vec3 pL = toL / max(d, 0.01);
                        float atten = pow(1.0 - d / rad, 1.8);
                        float pDiff = max(dot(N, pL), 0.0);
                        vec3 pH = normalize(pL + V);
                        float pSpec = pow(max(dot(N, pH), 0.0), shininess * 0.5) * 0.35;
                        color += (texAlbedo * pDiff + pSpec) * uPointLightCol[i] * atten * 1.65;
                    }
                }
            }

            // Atmospheric Fresnel Rim Lighting
            if (uRimEnabled > 0.5) {
                float rim = pow(1.0 - NdotV, 3.2) * 0.32;
                color += uLightColor * rim * (0.4 + 0.6 * shadow);
            }

            // Emissive & Combat Hit Flash
            color += texAlbedo * uEmissive * 1.45;
            color = mix(color, vec3(1.1, 0.95, 0.85), clamp(uHitFlash, 0.0, 1.0));

            // Exponential Height-Attenuated Atmospheric Fog
            float dist = length(uCamPos - vWorldPos);
            float heightAtten = exp(-max(vWorldPos.y, 0.0) * 0.06);
            float fogFactor = clamp(1.0 - exp(-dist * uFogDensity * (0.75 + 0.25 * heightAtten)), 0.0, 0.86);
            color = mix(color, uFogColor, fogFactor);

            fragColor = vec4(color, 1.0);
        }
    """

    // 4. Fullscreen Post-Process Shaders (Bloom Bright/Blur + ACES Filmic Composite + Motion Blur + Vignette)
    const val QUAD_VS = """#version 300 es
        layout(location = 0) in vec2 aPos;
        layout(location = 1) in vec2 aUv;
        out vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = vec4(aPos, 0.0, 1.0);
        }
    """

    const val BLOOM_EXTRACT_FS = """#version 300 es
        precision mediump float;
        in vec2 vUv;
        uniform sampler2D uScene;
        out vec4 fragColor;
        void main() {
            vec3 c = texture(uScene, vUv).rgb;
            float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
            float soft = smoothstep(0.68, 1.0, lum);
            fragColor = vec4(c * soft, 1.0);
        }
    """

    const val BLUR_FS = """#version 300 es
        precision mediump float;
        in vec2 vUv;
        uniform sampler2D uTex;
        uniform vec2 uDir;
        out vec4 fragColor;
        void main() {
            vec3 sum = texture(uTex, vUv).rgb * 0.227027;
            sum += texture(uTex, vUv + uDir * 1.3846).rgb * 0.316216;
            sum += texture(uTex, vUv - uDir * 1.3846).rgb * 0.316216;
            sum += texture(uTex, vUv + uDir * 3.2307).rgb * 0.070270;
            sum += texture(uTex, vUv - uDir * 3.2307).rgb * 0.070270;
            fragColor = vec4(sum, 1.0);
        }
    """

    const val COMPOSITE_FS = """#version 300 es
        precision highp float;
        in vec2 vUv;
        uniform sampler2D uScene;
        uniform sampler2D uBloom;
        uniform float uBloomStrength;
        uniform float uMotionBlur;
        out vec4 fragColor;

        vec3 acesFilm(vec3 x) {
            return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
        }

        void main() {
            vec3 scene = texture(uScene, vUv).rgb;
            if (uMotionBlur > 0.01) {
                vec2 dir = (vUv - vec2(0.5)) * uMotionBlur * 0.018;
                scene = (scene + texture(uScene, vUv - dir).rgb + texture(uScene, vUv - dir * 2.0).rgb) / 3.0;
            }
            vec3 bloom = texture(uBloom, vUv).rgb * uBloomStrength;
            vec3 col = acesFilm((scene + bloom) * 1.08);

            // Subtle cinematic vignette (Batman / PUBG contrast framing)
            float vig = distance(vUv, vec2(0.5));
            col *= smoothstep(0.92, 0.32, vig * 0.85);

            fragColor = vec4(col, 1.0);
        }
    """

    fun createFullscreenQuadVbo(): Int {
        val data = floatArrayOf(
            -1f, -1f, 0f, 0f,
             1f, -1f, 1f, 0f,
             1f,  1f, 1f, 1f,
            -1f, -1f, 0f, 0f,
             1f,  1f, 1f, 1f,
            -1f,  1f, 0f, 1f
        )
        val bufs = IntArray(1)
        GLES30.glGenBuffers(1, bufs, 0)
        val buf = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(data); position(0)
        }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, bufs[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        return bufs[0]
    }
}
