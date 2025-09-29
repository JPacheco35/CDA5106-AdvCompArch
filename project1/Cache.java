/* Main Cache Class:

    cacheSize: total size of cache (bytes)
    associativity: number of slots in each set
    blockSize: size of each block of cache (bytes)
    numSets: number of sets in cache
    numReads: keep track of how many reads
    numReadMiss: keep track of number of read misses
    numWrites: keep track of number of writes
    numWritesMiss: keep track of number of write misses
    numWriteBacks: keep track of number of write backs
    numWriteBacktoMainMem: keep track of each write back to the main memory
    replacePolicy: which replacement policy to use -- (0 = LRU, 1 = FIFO, 2 = OPT)
    inclusionPolicy: which inclusion policy to use -- (0 = noninclusive, 1 = inclusive)

    indexBits: block index bits
    offsetBits: block offset bits
    tagBits: block tag bits

    sets: array containing each "row" of cache stored here
    childCache: lower level cache (l1 --> l2)
    parentCache: higher level cache (l2 --> l1)

 */

public class Cache
{
    int cacheSize, associativity, blockSize, numSets, numReads, numReadMiss, numWrites, numWriteMiss, numWriteBacks, numWriteBackToMainMem, replacePolicy, inclusionPolicy;
    long indexBits, offsetBits, tagBits;

    Set[] sets;
    Cache childCache, parentCache;

    // Cache Class Creation
    public Cache(int cacheSize, int associativity, int blockSize, int replacePolicy, int inclusionPolicy, Cache childCache)
    {
        this.cacheSize = cacheSize;
        this.associativity = associativity;
        this.blockSize = blockSize;

        // calculate the number of sets needed
        numSets = cacheSize /((associativity * blockSize));

        // create set array in accordance with the provided replacement policy and create each row of cache

        // LRU
        if (replacePolicy == 0)
        {
            this.sets = new LRU[numSets];
            for(int i = 0; i < sets.length; i++) { sets[i] = new LRU(associativity, blockSize); }
        }

        // FIFO
        if (replacePolicy == 1)
        {
            this.sets = new FIFO[numSets];
            for(int i = 0; i < sets.length; i++) { sets[i] = new FIFO(associativity, blockSize); }
        }

        // OPT
        if (replacePolicy == 2)
        {
            this.sets = new OPT[numSets];
            for(int i = 0; i < sets.length; i++) { sets[i] = new OPT(associativity, blockSize); }
        }

        // set policies
        this.replacePolicy = replacePolicy;
        this.inclusionPolicy = inclusionPolicy;

        // calculate and set number of bits
        this.indexBits = log2(numSets);
        this.offsetBits = log2(blockSize);
        this.tagBits = 32 - indexBits - offsetBits;

        // set all logging numbers to 0
        this.numReads = 0;
        this.numReadMiss = 0;
        this.numWrites = 0;
        this.numWriteMiss = 0;
        this.numWriteBacks = 0;
        this.numWriteBackToMainMem = 0;

        // set childCache if there is one (null otherwise)
        this.childCache = childCache;
    }


    // Cache Write
    public void write(Long address)
    {
        // Add 1 to the write counter
        numWrites++;

        // get index & tag
        int index = (int) (address / blockSize) % sets.length;
        Long tag =  ( address / (sets.length * blockSize));

        // get the matching cache block
        Block block = sets[index].isHIT(tag);

        // Cache HIT
        if(block != null) { block.dirtyBit = true; }

        // Cache MISS
        else
        {
            // Add 1 to Write Misses
            numWriteMiss++;

            // Check for an invalid block
            Block victimBlock = sets[index].getInvalidBlock();

            // No invalid Block --> follow replacement policy to find your victim block
            if (victimBlock == null)
            {
                // get victim block
                victimBlock = sets[index].getVictimBlock();

                // if dirty block --> write back to lower cache
                if(victimBlock.dirtyBit)
                {
                    // add 1 to the number of total write backs
                    numWriteBacks++;

                    // childCache exists, write back to it
                    if(childCache != null)
                    {
                        // get victim address and write to it
                        Long victimAddress = (victimBlock.tag * sets.length + index) * blockSize;
                        childCache.write(victimAddress);
                    }

                    // block is now clean & invalid
                    victimBlock.dirtyBit = false;
                    victimBlock.isValid = false;
                }

                // Yes invalid Block -->  no write back needed, just invalidate
                else { victimBlock.isValid = false; }

                // Case: Inclusive cache with a childCache --> also invalidate block in parentCache if dirty, write to Main Memory
                if(inclusionPolicy == 1 && childCache == null)
                {
                    // get victim address and invalidate it
                    Long victimAddress = (victimBlock.tag * sets.length + index) * blockSize;
                    parentCache.invalidate(victimAddress);
                }
            }

            // get requested block from childCache to be written by reading it
            if(childCache != null)
            {
                // Case: OPT Policy --> write back tag to access stream for lookahead
                if(replacePolicy == 2)
                {
                    // get index for the child cache
                    int childIndex = (int) (address / blockSize) % childCache.sets.length;
                    ((OPT) childCache.sets[childIndex]).addToAccessList(true, address);
                }

                // Otherwise, just read the childCache
                else { childCache.read(address); }
            }

            // write victimBlock & set to dirty
            sets[index].write(victimBlock, tag);
            victimBlock.dirtyBit = true;
        }
    }


    // Cache Read
    public void read(Long address)
    {
        // add 1 to number of reads
        numReads++;

        // get index & tag
        int index = (int) (address / blockSize) % sets.length;
        Long tag = (address / ((long) sets.length * blockSize));

        // check for a tag match and get the block
        Block block = sets[index].isHIT(tag);

        // MISS
        if(block == null)
        {
            // add 1 to read miss total
            numReadMiss++;

            // look for invalid block
            Block victimBlock = sets[index].getInvalidBlock();

            // No invalid Block --> follow replacement policy to find your victim block
            if(victimBlock == null)
            {
                // get victim block
                victimBlock = sets[index].getVictimBlock();

                // if block is dirty --> write back to next level of cache
                if(victimBlock.dirtyBit)
                {
                    // add 1 to total number of write backs
                    numWriteBacks++;

                    // if there is a childCache --> write back
                    if(childCache != null)
                    {
                        // calculate address and write to ir
                        Long victimAddress = (victimBlock.tag * sets.length + index) * blockSize;
                        childCache.write(victimAddress);
                    }

                    // set victimBlock to invalid & clean
                    victimBlock.dirtyBit = false;
                    victimBlock.isValid = false;
                }

                // otherwise, just invalidate it
                else { victimBlock.isValid = false; }

                // Case: Inclusive cache with a childCache --> also invalidate block in parentCache if dirty, write to Main Memory
                if(inclusionPolicy == 1 && childCache == null)
                {
                    // get victim address and invalidate it
                    Long victimAddress = (victimBlock.tag * sets.length + index) * blockSize;
                    parentCache.invalidate(victimAddress);
                }
            }

            // get requested block from childCache to be written by reading it
            if(childCache != null)
            {
                // Case: OPT Policy --> write back tag to access stream for lookahead
                if(replacePolicy == 2)
                {
                    // get index for the child cache
                    int childIndex = (int) (address / blockSize) % childCache.sets.length;
                    ((OPT) childCache.sets[childIndex]).addToAccessList(true, address);
                }

                // Otherwise, just read the childCache
                else { childCache.read(address); }
            }

            // write victimBlock & set to dirty
            sets[index].write(victimBlock, tag);
        }
    }


    // Invalidate a Block
    public void invalidate(Long address)
    {
        // get index and tag
        int index = (int) (address / blockSize) % sets.length;
        Long tag =  ( address / (sets.length * blockSize));

        // write back to main memory, add 1 to total
        if(sets[index].invalidate(tag)) {numWriteBackToMainMem++;}
    }

    // wrapper function to return log 2 as an integer
    static int log2(int n) { return (int)(Math.log(n)/Math.log(2)); }
}


//////////////////////////////////////////////////////////////////////////////////////////////////////////////////


/* Cache Block Class:

    size: size of cache block (bytes)
    LRU-Rank: ranking for LRU replacement policy (not used otherwise)
    FIFO-Index: index number of order of when block was used
    dirtyBit: indicates if cache block is dirty
    isValid: indicates if cache block is valid
    tag: tag for cache block

 */

class Block
{
    // Class Fields
    int size, lruRank, fifoIndex;
    boolean dirtyBit, isValid;
    Long tag;


    // Class Instance Creation
    public Block(int blockSize)
    {
        size = blockSize;
        lruRank = 0;
        dirtyBit = false;
        isValid = false;
    }

    // Writing Cache Block with LRU Policy
    public void writeLRU(Long tag, int setLruRank)
    {
        readOrWrite(tag);
        lruRank = setLruRank;
    }

    public void writeFIFO(Long tag, int setFIFOIndex)
    {
        readOrWrite(tag);
        fifoIndex = setFIFOIndex;
    }

    // Reading Cache Block with LRU Policy
    public void readLRU(Long tag, int setLruRank)
    {
        readOrWrite(tag);
        lruRank = setLruRank;
    }

    public void readFIFO(Long tag, int setFIFOIndex)
    {
        readOrWrite(tag);
        fifoIndex = setFIFOIndex;
    }

    // Generic Cache Block Read/Write steps
    public void readOrWrite(Long tag)
    {
        this.tag = tag;
        isValid = true;
    }

    // Invalidate a Cache Block
    public boolean invalidate()
    {
        this.isValid = false;
        boolean temp = this.dirtyBit;
        this.dirtyBit = false;
        return temp;
    }
}