package org.rsmod.api.account.saver

public class StaleSaveException(characterId: Int, expectedVersion: Long) :
    IllegalStateException(
        "Save of character $characterId is older than the stored save (expected version $expectedVersion)"
    )
