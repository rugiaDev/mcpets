package fr.nocsy.mcpets.data;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.UUID;

public class PlayerSignal {

    private static final HashMap<UUID, SignalWrapper> orderMap = new HashMap<>();

    /**
     * Set the active signal for the player
     *
     * @deprecated 여러 펫 소환 환경에서 fromOwner() 가 첫 펫만 반환해
     *             원치 않는 펫의 signals 로 검사하던 버그. setSignal(UUID, Pet, String) 사용 권장.
     */
    @Deprecated
    public static void setSignal(UUID owner, String signal) {
        Pet pet = Pet.fromOwner(owner);
        if (pet == null)
            return;
        setSignal(owner, pet, signal);
    }

    /**
     * ★ 명시적 Pet 인스턴스 기반 등록.
     * setDefaultSignal / SignalStickListener.switchSignal 에서 호출 — fromOwner 우회.
     */
    public static void setSignal(UUID owner, Pet pet, String signal) {
        if (pet == null)
            return;

        int indexSignal = getSignalIndex(pet, signal);
        if (indexSignal == -1)
            return;

        SignalWrapper wrapper = new SignalWrapper();
        wrapper.setActiveSignal(signal);
        wrapper.setIndexSignal(indexSignal);
        wrapper.setPet(pet);

        orderMap.put(owner, wrapper);
    }

    /**
     * Get the active signal of the player
     */
    public static String getSignalTag(UUID owner) {
        if (orderMap.containsKey(owner)) {
            return orderMap.get(owner).getActiveSignal();
        }
        return null;
    }

    /**
     * Says whether or not the signal is compatible with the pet of the player.
     * ★ wrapper 등록된 pet 우선 — fromOwner 다중 소환 버그 회피.
     */
    public static boolean isCompatible(UUID owner, String signal) {
        Pet pet = orderMap.containsKey(owner) ? orderMap.get(owner).getPet() : Pet.fromOwner(owner);

        if (pet == null || !pet.isStillHere())
            return false;

        return pet.getSignals().contains(signal);
    }

    /**
     * Get the index of the signal of the pet (-1 if doesn't exists)
     */
    public static int getSignalIndex(@NotNull Pet pet, String signal) {
        if (pet.getSignals().isEmpty())
            return -1;

        int i = 0;
        for (String s : pet.getSignals()) {
            if (s.equalsIgnoreCase(signal))
                return i;
            i++;
        }
        return -1;
    }

    /**
     * Set the default signal to cast for the pet summoned
     */
    public static void setDefaultSignal(UUID owner, @NotNull Pet pet) {
        if (pet.getSignals().isEmpty())
            return;

        String signal = pet.getSignals().getFirst();
        // ★ 명시적 Pet 전달 — fromOwner 가 (소환 순서에 따라) 다른 펫 반환하던 버그 회피
        setSignal(owner, pet, signal);
    }

    public static String getNextSignal(UUID owner) {
        if (orderMap.containsKey(owner)) {
            // ★ wrapper.pet 사용 — Pet.fromOwner 은 다중 소환 시 첫 펫만 반환하던 버그.
            //   stick 으로부터 setSignal 시 이미 정확한 pet 인스턴스 저장됨.
            //   다른 펫 먼저 소환 + 시그널 펫 2번째 시 cycle 이 잘못된 펫 signals 참조 → 시그널 stuck.
            SignalWrapper wrapper = orderMap.get(owner);
            Pet pet = wrapper.getPet();
            if (pet == null)
                return null;

            if (pet.getSignals().isEmpty())
                return null;

            int newIndex = wrapper.getIndexSignal() + 1;
            if (pet.getSignals().size() <= newIndex)
                newIndex = 0;

            return pet.getSignals().get(newIndex);
        }

        return null;
    }
}

class SignalWrapper {
    @Getter
    @Setter
    private String activeSignal;

    @Getter
    @Setter
    private int indexSignal;

    @Getter
    @Setter
    private Pet pet;
}
