package flyfire.data.model;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * Nạp model glTF 2.0 nhị phân ({@code .glb}) tự chứa texture PNG, skinning tối đa 5 xương
 * và animation {@code WindSway} (không phụ thuộc thư viện ngoài).
 */
public class GlbModelData implements Disposable {

    public static final int MAX_BONES = 5;

    private static final int GLB_MAGIC = 0x46546C67;
    private static final int CHUNK_JSON = 0x4E4F534A;
    private static final int CHUNK_BIN = 0x004E4942;

    private static final int COMP_UNSIGNED_BYTE = 5121;
    private static final int COMP_UNSIGNED_SHORT = 5123;
    private static final int COMP_UNSIGNED_INT = 5125;
    private static final int COMP_FLOAT = 5126;

    public final Mesh mesh;
    public final Texture texture;
    public final boolean skinned;
    public final boolean animated;
    public final float animDuration;

    private final int boneCount;
    private final Vector3[] restTranslations;
    private final Matrix4[] inverseBindMatrices;
    private final float[] keyTimes;
    // [jointIndex][keyIndex * 4 + 0..3]
    private final float[][] jointKeyQuats;

    // Scratch buffers cho tính toán ma trận xương mỗi frame
    private final Matrix4[] localMats;
    private final Matrix4[] globalMats;
    private final Quaternion tmpQ0 = new Quaternion();
    private final Quaternion tmpQ1 = new Quaternion();

    public GlbModelData(FileHandle file) {
        if (file == null || !file.exists()) {
            throw new GdxRuntimeException("GLB file not found: " + file);
        }

        byte[] raw = file.readBytes();
        ByteBuffer bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        int magic = bb.getInt();
        int version = bb.getInt();
        bb.getInt(); // totalLength
        if (magic != GLB_MAGIC || version != 2) {
            throw new GdxRuntimeException("Unsupported GLB header: " + file.path());
        }

        String jsonStr = null;
        byte[] binData = null;

        while (bb.remaining() >= 8) {
            int chunkLen = bb.getInt();
            int chunkType = bb.getInt();
            byte[] chunkBytes = new byte[chunkLen];
            bb.get(chunkBytes);
            if (chunkType == CHUNK_JSON) {
                jsonStr = new String(chunkBytes, StandardCharsets.UTF_8);
            } else if (chunkType == CHUNK_BIN) {
                binData = chunkBytes;
            }
        }

        if (jsonStr == null || binData == null) {
            throw new GdxRuntimeException("Invalid GLB chunks: " + file.path());
        }

        JsonValue root = new JsonReader().parse(jsonStr);
        JsonValue accessors = root.get("accessors");
        JsonValue bufferViews = root.get("bufferViews");
        JsonValue nodes = root.get("nodes");

        JsonValue primitive = root.get("meshes").get(0).get("primitives").get(0);
        JsonValue attrs = primitive.get("attributes");

        int posAccIdx = attrs.getInt("POSITION");
        int normAccIdx = attrs.getInt("NORMAL");
        int uvAccIdx = attrs.getInt("TEXCOORD_0");
        int idxAccIdx = primitive.getInt("indices");

        boolean hasSkin = attrs.has("JOINTS_0") && attrs.has("WEIGHTS_0") && root.has("skins");
        this.skinned = hasSkin;

        float[] pos = readFloatAccessor(accessors.get(posAccIdx), bufferViews, binData, 3);
        float[] norm = readFloatAccessor(accessors.get(normAccIdx), bufferViews, binData, 3);
        float[] uv = readFloatAccessor(accessors.get(uvAccIdx), bufferViews, binData, 2);
        short[] indices = readIndexAccessorAsShorts(accessors.get(idxAccIdx), bufferViews, binData);

        int vCount = pos.length / 3;
        float[] joints = null;
        float[] weights = null;
        if (hasSkin) {
            joints = readJointsAsFloats(accessors.get(attrs.getInt("JOINTS_0")), bufferViews, binData);
            weights = readFloatAccessor(accessors.get(attrs.getInt("WEIGHTS_0")), bufferViews, binData, 4);
        }

        // Đóng gói vertex format thống nhất: Pos(3) + Normal(3) + UV(2) + JointIdx(4) + JointWeight(4) = 16 floats
        int stride = 16;
        float[] vertices = new float[vCount * stride];
        for (int i = 0; i < vCount; i++) {
            int vo = i * stride;
            vertices[vo]     = pos[i * 3];
            vertices[vo + 1] = pos[i * 3 + 1];
            vertices[vo + 2] = pos[i * 3 + 2];
            vertices[vo + 3] = norm[i * 3];
            vertices[vo + 4] = norm[i * 3 + 1];
            vertices[vo + 5] = norm[i * 3 + 2];
            vertices[vo + 6] = uv[i * 2];
            vertices[vo + 7] = uv[i * 2 + 1];

            if (hasSkin) {
                vertices[vo + 8]  = joints[i * 4];
                vertices[vo + 9]  = joints[i * 4 + 1];
                vertices[vo + 10] = joints[i * 4 + 2];
                vertices[vo + 11] = joints[i * 4 + 3];
                vertices[vo + 12] = weights[i * 4];
                vertices[vo + 13] = weights[i * 4 + 1];
                vertices[vo + 14] = weights[i * 4 + 2];
                vertices[vo + 15] = weights[i * 4 + 3];
            } else {
                vertices[vo + 8] = 0f;
                vertices[vo + 9] = 0f;
                vertices[vo + 10] = 0f;
                vertices[vo + 11] = 0f;
                vertices[vo + 12] = 1f;
                vertices[vo + 13] = 0f;
                vertices[vo + 14] = 0f;
                vertices[vo + 15] = 0f;
            }
        }

        this.mesh = new Mesh(
            true,
            vCount,
            indices.length,
            VertexAttribute.Position(),
            VertexAttribute.Normal(),
            VertexAttribute.TexCoords(0),
            new VertexAttribute(VertexAttributes.Usage.Generic, 4, "a_jointIndices"),
            new VertexAttribute(VertexAttributes.Usage.Generic, 4, "a_jointWeights")
        );
        this.mesh.setVertices(vertices);
        this.mesh.setIndices(indices);

        // Nạp texture PNG nhúng trong GLB
        JsonValue imgBv = bufferViews.get(root.get("images").get(0).getInt("bufferView"));
        int imgOff = imgBv.getInt("byteOffset", 0);
        int imgLen = imgBv.getInt("byteLength");
        Pixmap pixmap = new Pixmap(binData, imgOff, imgLen);
        this.texture = new Texture(pixmap);
        this.texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        this.texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pixmap.dispose();

        // Nạp skin & animation WindSway (nếu có)
        if (hasSkin) {
            JsonValue skin = root.get("skins").get(0);
            JsonValue jointNodeIds = skin.get("joints");
            this.boneCount = Math.min(MAX_BONES, jointNodeIds.size);
            this.restTranslations = new Vector3[boneCount];
            this.inverseBindMatrices = new Matrix4[boneCount];
            this.localMats = new Matrix4[boneCount];
            this.globalMats = new Matrix4[boneCount];

            float[] ibmRaw = readFloatAccessor(
                accessors.get(skin.getInt("inverseBindMatrices")),
                bufferViews,
                binData,
                16
            );

            int[] nodeToJoint = new int[nodes.size];
            for (int i = 0; i < nodeToJoint.length; i++) {
                nodeToJoint[i] = -1;
            }

            for (int j = 0; j < boneCount; j++) {
                int nodeId = jointNodeIds.getInt(j);
                nodeToJoint[nodeId] = j;
                JsonValue node = nodes.get(nodeId);
                JsonValue tr = node.get("translation");
                if (tr != null && tr.size >= 3) {
                    restTranslations[j] = new Vector3(tr.getFloat(0), tr.getFloat(1), tr.getFloat(2));
                } else {
                    restTranslations[j] = new Vector3();
                }
                inverseBindMatrices[j] = new Matrix4();
                System.arraycopy(ibmRaw, j * 16, inverseBindMatrices[j].val, 0, 16);
                localMats[j] = new Matrix4();
                globalMats[j] = new Matrix4();
            }

            if (root.has("animations") && root.get("animations").size > 0) {
                JsonValue anim = root.get("animations").get(0);
                JsonValue samplers = anim.get("samplers");
                JsonValue channels = anim.get("channels");

                int inputAcc = samplers.get(0).getInt("input");
                this.keyTimes = readFloatAccessor(accessors.get(inputAcc), bufferViews, binData, 1);
                this.animDuration = (keyTimes.length > 0) ? keyTimes[keyTimes.length - 1] : 0f;
                this.jointKeyQuats = new float[boneCount][];

                for (int c = 0; c < channels.size; c++) {
                    JsonValue ch = channels.get(c);
                    int targetNode = ch.get("target").getInt("node");
                    int jIdx = (targetNode >= 0 && targetNode < nodeToJoint.length) ? nodeToJoint[targetNode] : -1;
                    if (jIdx < 0 || jIdx >= boneCount) {
                        continue;
                    }
                    int samplerIdx = ch.getInt("sampler");
                    int outAcc = samplers.get(samplerIdx).getInt("output");
                    this.jointKeyQuats[jIdx] = readFloatAccessor(accessors.get(outAcc), bufferViews, binData, 4);
                }
                this.animated = this.animDuration > 0.001f && this.keyTimes.length >= 2;
            } else {
                this.animated = false;
                this.animDuration = 0f;
                this.keyTimes = null;
                this.jointKeyQuats = null;
            }
        } else {
            this.boneCount = 0;
            this.restTranslations = null;
            this.inverseBindMatrices = null;
            this.localMats = null;
            this.globalMats = null;
            this.animated = false;
            this.animDuration = 0f;
            this.keyTimes = null;
            this.jointKeyQuats = null;
        }
    }

    /**
     * Tính mảng 5 ma trận skinning {@code Global[j] * InverseBind[j]} tại thời điểm {@code timeSeconds}.
     */
    public void computeSkinMatrices(float timeSeconds, Matrix4[] outBones) {
        if (!animated || boneCount == 0) {
            for (int i = 0; i < outBones.length; i++) {
                outBones[i].idt();
            }
            return;
        }

        float t = timeSeconds % animDuration;
        if (t < 0f) {
            t += animDuration;
        }

        int k0 = 0;
        int k1 = keyTimes.length - 1;
        while (k0 + 1 < k1) {
            int mid = (k0 + k1) >>> 1;
            if (keyTimes[mid] <= t) {
                k0 = mid;
            } else {
                k1 = mid;
            }
        }
        float span = Math.max(1e-5f, keyTimes[k1] - keyTimes[k0]);
        float alpha = Math.max(0f, Math.min(1f, (t - keyTimes[k0]) / span));

        for (int j = 0; j < boneCount; j++) {
            float[] qArr = jointKeyQuats[j];
            if (qArr != null) {
                int o0 = k0 * 4;
                int o1 = k1 * 4;
                tmpQ0.set(qArr[o0], qArr[o0 + 1], qArr[o0 + 2], qArr[o0 + 3]);
                tmpQ1.set(qArr[o1], qArr[o1 + 1], qArr[o1 + 2], qArr[o1 + 3]);
                tmpQ0.slerp(tmpQ1, alpha);
                localMats[j].set(restTranslations[j], tmpQ0);
            } else {
                localMats[j].setToTranslation(restTranslations[j]);
            }

            if (j == 0) {
                globalMats[0].set(localMats[0]);
            } else {
                globalMats[j].set(globalMats[j - 1]).mul(localMats[j]);
            }
            outBones[j].set(globalMats[j]).mul(inverseBindMatrices[j]);
        }
        for (int j = boneCount; j < outBones.length; j++) {
            outBones[j].idt();
        }
    }

    private static ByteBuffer sliceAccessor(JsonValue acc, JsonValue bufferViews, byte[] binData) {
        int bvIdx = acc.getInt("bufferView");
        JsonValue bv = bufferViews.get(bvIdx);
        int bvOff = bv.getInt("byteOffset", 0);
        int accOff = acc.getInt("byteOffset", 0);
        int totalOff = bvOff + accOff;
        return ByteBuffer.wrap(binData, totalOff, binData.length - totalOff).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static float[] readFloatAccessor(JsonValue acc, JsonValue bufferViews, byte[] binData, int comps) {
        int count = acc.getInt("count");
        int compType = acc.getInt("componentType");
        if (compType != COMP_FLOAT) {
            throw new GdxRuntimeException("Expected FLOAT accessor, got componentType=" + compType);
        }
        ByteBuffer bb = sliceAccessor(acc, bufferViews, binData);
        float[] out = new float[count * comps];
        for (int i = 0; i < out.length; i++) {
            out[i] = bb.getFloat();
        }
        return out;
    }

    private static float[] readJointsAsFloats(JsonValue acc, JsonValue bufferViews, byte[] binData) {
        int count = acc.getInt("count");
        int compType = acc.getInt("componentType");
        ByteBuffer bb = sliceAccessor(acc, bufferViews, binData);
        float[] out = new float[count * 4];
        for (int i = 0; i < out.length; i++) {
            if (compType == COMP_UNSIGNED_BYTE) {
                out[i] = bb.get() & 0xFF;
            } else if (compType == COMP_UNSIGNED_SHORT) {
                out[i] = bb.getShort() & 0xFFFF;
            } else {
                out[i] = bb.getFloat();
            }
        }
        return out;
    }

    private static short[] readIndexAccessorAsShorts(JsonValue acc, JsonValue bufferViews, byte[] binData) {
        int count = acc.getInt("count");
        int compType = acc.getInt("componentType");
        ByteBuffer bb = sliceAccessor(acc, bufferViews, binData);
        short[] out = new short[count];
        for (int i = 0; i < count; i++) {
            if (compType == COMP_UNSIGNED_SHORT) {
                out[i] = bb.getShort();
            } else if (compType == COMP_UNSIGNED_INT) {
                out[i] = (short) bb.getInt();
            } else {
                out[i] = (short) (bb.get() & 0xFF);
            }
        }
        return out;
    }

    @Override
    public void dispose() {
        mesh.dispose();
        texture.dispose();
    }
}
