package com.ecosphere.sim;

import com.google.gson.*;
import com.google.gson.stream.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Demonstrates a Memento caretaker with strict versioned JSON, atomic saves and clear recoverable errors. */
public final class SaveService {
    /** Demonstrates an immutable slot description; invalid files stay visible and never replace a running world. */
    public record SlotInfo(int slot,String savedAt,double simTime,String error,boolean exists) { }
    /** Demonstrates a checked error boundary between persistence and the game UI. */
    public static final class SaveException extends IOException {
        private static final long serialVersionUID=1L;
        public SaveException(String message,Throwable cause) { super(message,cause); }
    }
    private static final int SLOT_COUNT=3;
    private static final long MAX_FILE_BYTES=64L*1024*1024;
    private final Path directory;
    private final Gson gson=new GsonBuilder().serializeNulls().setPrettyPrinting().disableJdkUnsafe()
            .setStrictness(Strictness.STRICT).create();
    public SaveService() { this(Path.of(System.getProperty("user.home"),"EcoSphere","saves")); }
    public SaveService(Path directory) { this.directory=Objects.requireNonNull(directory).toAbsolutePath().normalize(); }
    public Path directory() { return directory; }
    public Path slotPath(int slot) {
        if(slot<1||slot>SLOT_COUNT)throw new IllegalArgumentException("Save slot must be 1, 2 or 3");
        return directory.resolve("slot-"+slot+".json");
    }
    public SaveData capture(Simulation simulation) { return simulation.snapshot(Instant.now().toString()); }
    public SaveData save(int slot,Simulation simulation) throws SaveException { return save(slotPath(slot),simulation); }
    public Simulation load(int slot) throws SaveException { return load(slotPath(slot)); }
    public SaveData save(Path path,Simulation simulation) throws SaveException {
        Path temporary=null;
        try {
            SaveData data=capture(simulation);
            validateShape(gson.toJsonTree(data),SaveData.class,"save",0);
            Path absolute=path.toAbsolutePath().normalize(),parent=absolute.getParent();
            Files.createDirectories(parent);temporary=Files.createTempFile(parent,".ecosphere-",".tmp");
            Files.writeString(temporary,gson.toJson(data),StandardCharsets.UTF_8);
            if(Files.size(temporary)>MAX_FILE_BYTES)throw new IOException("Save exceeds 64 MiB limit");
            try { Files.move(temporary,absolute,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException unsupported) { Files.move(temporary,absolute,StandardCopyOption.REPLACE_EXISTING); }
            return data;
        } catch(IOException|RuntimeException error) { throw new SaveException("Could not save: "+detail(error),error); }
        finally { if(temporary!=null)try{Files.deleteIfExists(temporary);}catch(IOException ignored){ /* Original save/error stays authoritative. */ } }
    }
    public Simulation load(Path path) throws SaveException {
        SaveData data=read(path);
        try { return Simulation.restore(data); }
        catch(RuntimeException error) { throw new SaveException("Corrupt save: "+detail(error),error); }
    }
    public SaveData read(Path path) throws SaveException {
        try {
            if(Files.size(path)>MAX_FILE_BYTES)throw new IllegalArgumentException("Save exceeds 64 MiB limit");
            JsonElement root;
            try(var reader=new JsonReader(Files.newBufferedReader(path,StandardCharsets.UTF_8))) {
                reader.setStrictness(Strictness.STRICT);reader.setNestingLimit(64);root=gson.fromJson(reader,JsonElement.class);
                if(reader.peek()!=JsonToken.END_DOCUMENT)throw new IllegalArgumentException("Unexpected content after JSON document");
            }
            if(root==null||!root.isJsonObject()||!root.getAsJsonObject().has("version"))throw new IllegalArgumentException("Missing save version");
            var version=root.getAsJsonObject().get("version");
            if(!version.isJsonPrimitive()||!version.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException("Save version must be an integer");
            int number=version.getAsBigDecimal().intValueExact();
            if(number==1) {
                var object=root.getAsJsonObject();object.addProperty("version",2);
                var lod=new JsonObject();lod.addProperty("enabled",false);lod.addProperty("x",2048);lod.addProperty("y",2048);lod.addProperty("radius",600);object.add("lod",lod);number=2;
            }
            if(number==2) {
                for(var entity:root.getAsJsonObject().getAsJsonArray("entities")) {
                    var animal=entity.getAsJsonObject().get("animal");if(animal==null||animal.isJsonNull())continue;
                    animal.getAsJsonObject().add("avoidance",gson.toJsonTree(new SaveData.AvoidanceData(false,0,0,0,0,Double.MAX_VALUE,0,0,0,0,0,0)));
                }
                root.getAsJsonObject().addProperty("version",3);number=3;
            }
            if(number!=SaveData.currentVersion())throw new SaveException("Unsupported save version "+number+" (supported: "+SaveData.currentVersion()+")",null);
            validateShape(root,SaveData.class,"save",0);
            SaveData data=gson.fromJson(root,SaveData.class);Instant.parse(data.savedAt());return data;
        } catch(NoSuchFileException error) { throw new SaveException("Save file not found: "+path.getFileName(),error); }
        catch(SaveException error) { throw error; }
        catch(IOException error) { throw new SaveException("Could not read save: "+detail(error),error); }
        catch(RuntimeException error) { throw new SaveException("Corrupt save: "+detail(error),error); }
    }
    public List<SlotInfo> slots() {
        var result=new ArrayList<SlotInfo>();
        for(int slot=1;slot<=SLOT_COUNT;slot++) {
            Path path=slotPath(slot);
            if(!Files.exists(path)) {result.add(new SlotInfo(slot,null,0,null,false));continue;}
            try {var data=read(path);result.add(new SlotInfo(slot,data.savedAt(),data.simTime(),null,true));}
            catch(SaveException error) {result.add(new SlotInfo(slot,null,0,error.getMessage(),true));}
        }
        return List.copyOf(result);
    }
    /** Validates required record fields and scalar types before Gson can substitute missing primitive defaults. */
    @SuppressWarnings({"rawtypes","unchecked"})
    private void validateShape(JsonElement value,Type type,String path,int depth) {
        if(depth>48)throw new IllegalArgumentException("Save nesting is too deep at "+path);
        if(value.isJsonNull()) {
            if(type instanceof Class<?> cls && cls.isPrimitive())throw new IllegalArgumentException("Null value at "+path);
            return;
        }
        if(type instanceof ParameterizedType parameterized) {
            Type[] arguments=parameterized.getActualTypeArguments();
            if(parameterized.getRawType()==List.class) {
                if(!value.isJsonArray())throw new IllegalArgumentException("Expected list at "+path);
                for(var child:value.getAsJsonArray())validateShape(child,arguments[0],path+"[]",depth+1);
            } else if(parameterized.getRawType()==Map.class) {
                if(!value.isJsonObject())throw new IllegalArgumentException("Expected counters at "+path);
                for(var entry:value.getAsJsonObject().entrySet()) {
                    Enum.valueOf((Class)arguments[0],entry.getKey());validateShape(entry.getValue(),arguments[1],path+"."+entry.getKey(),depth+1);
                }
            } else throw new IllegalArgumentException("Unsupported field type at "+path);
            return;
        }
        Class<?> cls=(Class<?>)type;
        if(cls.isRecord()) {
            if(!value.isJsonObject())throw new IllegalArgumentException("Expected object at "+path);
            var object=value.getAsJsonObject();var components=cls.getRecordComponents();
            if(object.size()!=components.length)throw new IllegalArgumentException("Missing or unknown fields at "+path);
            for(var component:components) {
                if(!object.has(component.getName()))throw new IllegalArgumentException("Missing "+path+"."+component.getName());
                validateShape(object.get(component.getName()),component.getGenericType(),path+"."+component.getName(),depth+1);
            }
        } else {
            if(!value.isJsonPrimitive())throw new IllegalArgumentException("Expected scalar at "+path);
            var primitive=value.getAsJsonPrimitive();
            if(cls==String.class||cls.isEnum()) {
                if(!primitive.isString())throw new IllegalArgumentException("Expected text at "+path);
                if(cls.isEnum())Enum.valueOf((Class)cls,primitive.getAsString());
            } else if(cls==boolean.class) {
                if(!primitive.isBoolean())throw new IllegalArgumentException("Expected boolean at "+path);
            } else {
                if(!primitive.isNumber())throw new IllegalArgumentException("Expected number at "+path);
                if(cls==double.class) {if(!Double.isFinite(primitive.getAsDouble()))throw new IllegalArgumentException("Non-finite number at "+path);}
                else if(cls==int.class)Integer.parseInt(primitive.getAsString());else Long.parseLong(primitive.getAsString());
            }
        }
    }
    private static String detail(Throwable error) {
        String message=error.getMessage();return message==null||message.isBlank() ? error.getClass().getSimpleName() : message;
    }
}
