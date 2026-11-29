package com.yanza.monsterhunter;

import android.content.res.AssetManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Validated MBAC bone hierarchy and rigid vertex-to-bone ownership ranges. */
final class BoneSkeleton {
    final int[] parent;
    final int[] vertexOwner;
    final float[][] worldMatrix12_12;

    private BoneSkeleton(int[] parent, int[] vertexOwner, float[][] worldMatrix12_12) {
        this.parent=parent; this.vertexOwner=vertexOwner; this.worldMatrix12_12=worldMatrix12_12;
    }

    static BoneSkeleton read(AssetManager assets, String name, int vertexCount) throws IOException {
        InputStream in=assets.open(name);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] chunk=new byte[4096]; int n;
        while((n=in.read(chunk))!=-1) out.write(chunk,0,n);
        in.close();
        String json=new String(out.toByteArray(),"UTF-8").trim();
        // The archived exporter appended the two literal characters "\\n" after the JSON root.
        if(json.endsWith("\\\\n")) json=json.substring(0,json.length()-2).trim();
        try {
            JSONObject root=new JSONObject(json);
            JSONArray bones=root.getJSONArray("bones");
            int count=bones.length();
            if(count==0 || count>4096) throw new IOException("invalid skeleton bone count "+count);
            int[] parent=new int[count], owner=new int[vertexCount];
            float[][] matrices=new float[count][12];
            java.util.Arrays.fill(owner,-1);
            for(int i=0;i<count;i++) {
                JSONObject b=bones.getJSONObject(i);
                if(b.getInt("index")!=i) throw new IOException("non-contiguous bone index at "+i);
                parent[i]=b.getInt("parent");
                if(parent[i]>=count || parent[i]<-1 || (i==0 && parent[i]!=-1))
                    throw new IOException("invalid parent for bone "+i);
                int start=b.getInt("vertex_start"), end=b.getInt("vertex_end");
                if(start<0 || end<start || end>vertexCount)
                    throw new IOException("invalid vertex range for bone "+i);
                for(int v=start;v<end;v++) {
                    if(owner[v]!=-1) throw new IOException("overlapping vertex ranges at "+v);
                    owner[v]=i;
                }
                JSONArray m=b.getJSONArray("world_matrix_12_12");
                if(m.length()!=12) throw new IOException("bone "+i+" matrix is not 3x4");
                for(int j=0;j<12;j++) matrices[i][j]=(float)m.getDouble(j);
            }
            for(int v=0;v<vertexCount;v++)
                if(owner[v]<0) throw new IOException("vertex "+v+" has no bone owner");
            byte[] state=new byte[count];
            for(int i=0;i<count;i++) visit(i,parent,state);
            return new BoneSkeleton(parent,owner,matrices);
        } catch(org.json.JSONException e) {
            throw new IOException("invalid skeleton JSON",e);
        }
    }

    private static void visit(int bone,int[] parent,byte[] state) throws IOException {
        if(state[bone]==2) return;
        if(state[bone]==1) throw new IOException("bone hierarchy cycle at "+bone);
        state[bone]=1;
        if(parent[bone]>=0) visit(parent[bone],parent,state);
        state[bone]=2;
    }
}
