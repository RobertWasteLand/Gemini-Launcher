package zombie.core.skinnedmodel.model;

public final class VertexBufferObject {
    int[] elements;
    Vbo handle;
    private final VertexFormat vertexFormat = null;

    public VertexBufferObject(VertexArray vertices, int[] elements, boolean bReverse) {
    }

    public static final class VertexFormat {
        public VertexElement getElement(int index) {
            return null;
        }

        public int indexOf(VertexType vertexType) {
            return -1;
        }

        public int getStride() {
            return 0;
        }
    }

    public static final class VertexElement {
        public int byteOffset;
    }

    public static final class VertexArray {
        public final java.nio.ByteBuffer buffer = null;

        public VertexArray(VertexFormat format, int numVertices) {
        }
    }

    public static final class Vbo {
        public int vboId;
    }

    public enum VertexType {
        VertexArray,
        NormalArray,
        TextureCoordArray,
        BlendWeightArray,
        BlendIndexArray
    }
}
