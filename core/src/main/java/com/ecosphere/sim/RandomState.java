package com.ecosphere.sim;

import java.io.*;
import java.util.Base64;
import java.util.Random;

/** Demonstrates encapsulation of java.util.Random's complete portable serial form, including its Gaussian cache. */
public final class RandomState {
    private static final int MAX_BYTES=1024;
    private static final String INITIAL=capture(new Random(0));
    public static String initial() { return INITIAL; }
    private RandomState() { }
    public static String capture(Random random) {
        if(random.getClass()!=Random.class)throw new IllegalArgumentException("Unsupported Random implementation: "+random.getClass().getSimpleName());
        try {
            var bytes=new ByteArrayOutputStream();try(var output=new ObjectOutputStream(bytes)){output.writeObject(random);}
            return Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch(IOException error) { throw new IllegalStateException("Cannot capture random state",error); }
    }
    public static Random restore(String encoded) {
        if(INITIAL.equals(encoded))return new Random(0);
        try {
            if(encoded==null||encoded.length()>MAX_BYTES*2)throw new IllegalArgumentException("Invalid random state length");
            byte[] bytes=Base64.getDecoder().decode(encoded);
            if(bytes.length>MAX_BYTES)throw new IllegalArgumentException("Random state is too large");
            try(var input=new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                input.setObjectInputFilter(info->{
                    if(info.depth()>2||info.references()>4||info.streamBytes()>MAX_BYTES)return ObjectInputFilter.Status.REJECTED;
                    return info.serialClass()==null ? ObjectInputFilter.Status.UNDECIDED
                            : info.serialClass()==Random.class ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
                });
                Object value=input.readObject();
                if(value.getClass()!=Random.class||input.read()!=-1)throw new IllegalArgumentException("Invalid random state payload");
                return (Random)value;
            }
        } catch(IOException|ClassNotFoundException|RuntimeException error) {
            throw new IllegalArgumentException("Invalid random state",error);
        }
    }
}
