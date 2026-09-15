package com.moon.polydub;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Provider facts derived only from documented API responses. */
public final class ProviderCapabilities {
    public enum State {
        AVAILABLE,
        PLAN_RESTRICTED,
        NOT_EXPOSED,
        CONNECTION_ERROR,
        UNKNOWN
    }

    public static final class Capability {
        public final State state;
        public final String reason;
        public Capability(State state,String reason){
            this.state=state;
            this.reason=reason==null?"":reason;
        }
    }

    private final Map<String,Capability> values=new LinkedHashMap<>();

    public ProviderCapabilities set(String key,State state,String reason){
        values.put(key,new Capability(state,reason));
        return this;
    }

    public Capability get(String key){
        Capability value=values.get(key);
        return value==null?new Capability(State.UNKNOWN,"Chưa đồng bộ"):value;
    }

    public Map<String,Capability> all(){
        return Collections.unmodifiableMap(values);
    }
}
