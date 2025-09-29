import java.util.ArrayList; // used in OPT policy for lookahead

/* CacheSet Class:

    associativity: number of slots in each set
    blockSize: size of each block of cache (bytes)
    blocks: array of in the set

 */

public abstract class Set
{
    int associativity, blockSize;
    Block[] blocks;

    // Constructor Method for every type of Set
    abstract void write(Block block, Long tag); // write block
    abstract void read(Block block, Long tag); // read block
    abstract Block isHIT(Long tag); // check if HIT/MISS
    abstract Block getVictimBlock(); // find victim block to evict (Replacement Policy)
    abstract Block getInvalidBlock(); // find an invalid block
    abstract Block[] getBlocks(); // getting blocks

    // look for block to invalidate, returns TRUE if found
    public Boolean invalidate(Long tag)
    {
        for(int i = 0; i < blocks.length; i++)
        {
            // Case: dirty block --> write back to main meme and return true
            if(tag.equals(blocks[i].tag) && blocks[i].isValid) { return blocks[i].invalidate(); }
        }

        // Block Not Found --> False
        return false;
    }
}


///////////////////////////////////////////////////////////////////////////////////////////////////////////////


/* LRU Class:

    lruCount: the current number which is given to blocks on a read/write, used to determine the next block to replace

 */

class LRU extends Set
{
    int lruCount;

    // LRU Class Creation
    public LRU(int associativity, int blockSize)
    {
        this.associativity = associativity;
        this.blockSize = blockSize;

        // create array of blocks and fill it in
        blocks = new Block[associativity];
        for(int i = 0; i < blocks.length; i++) { blocks[i] = new Block(blockSize); }

        // LRU Count begins at 0
        lruCount = 0;
    }

    // write a block, update its LRU count
    public void write(Block block, Long tag) {
        block.writeLRU(tag, ++lruCount);
    }

    // read a block, update its LRU count
    public void read(Block block, Long tag) { block.readLRU(tag, ++lruCount);}


    // check if a block is a hit/miss
    public Block isHIT(Long tag)
    {
        // run through entire block array and check each one
        for (int i = 0; i < blocks.length; i++)
        {
            // Case: HIT
            if(tag.equals(blocks[i].tag) && blocks[i].isValid)
            {
                // update block's LRU count and return that block
                blocks[i].lruRank = ++lruCount;
                return blocks[i];
            }
        }

        // if we reach here, block not found --> MISS
        return null;
    }


    // Get the Victim Block to evict (LRU Replacement Policy)
    public Block getVictimBlock()
    {
        // start with the very first block
        Block victim = blocks[0];

        // iterate through each block, keeping track of the lowest LRU ranked block
        for(int i = 1; i < blocks.length; i++) { if(blocks[i].lruRank < victim.lruRank) { victim = blocks[i]; } }

        // return the lowest ranked block
        return victim;
    }

    // Returns an invalid block
    public Block getInvalidBlock()
    {
        // iterate thorugh each block, return the first one that is invalid
        for(int i = 0; i < blocks.length; i++) { if(blocks[i].isValid == false) { return blocks[i]; } }

        // if we reach here --> NO INVALID BLOCKS
        return null;
    }

    // Just returns the array of blocks
    public Block[] getBlocks() {
        return blocks;
    }

}


///////////////////////////////////////////////////////////////////////////////////////////////////////////////


/* OPT Class:

    accessList: lookahead array to see what accesses occur and when
    accessListWrite: lookahead array to of accessList stores whether access if Read/Write
    accessIndex: keep track of how many accesses we've done so far

 */
class OPT extends Set
{
    int accessIndex;

    ArrayList<Long> accessList;
    ArrayList<Boolean> accessListWrites;

    // Class Creation
    public OPT(int associativity, int blockSize)
    {
        this.associativity = associativity;
        this.blockSize = blockSize;
        this.accessIndex = 0;
        this.accessList = new ArrayList<Long>();
        this.accessListWrites = new ArrayList<Boolean>();

        // create block array and fill with blocks
        blocks = new Block[associativity];
        for(int i = 0; i < blocks.length; i++) { blocks[i] = new Block(blockSize); }
    }

    // Write Block
    public void write(Block block, Long tag)
    {
        block.readOrWrite(tag);
        accessIndex++;
    }

    // Read Block
    public void read(Block block, Long tag)
    {
        block.readOrWrite(tag);
        accessIndex++;
    }

    // check if block is found (HIT/MISS) returns block if exists
    public Block isHIT(Long tag)
    {
        // iterate through each block -- return block if tag matches and block is valid
        for (int i = 0; i < blocks.length; i++)
        {
            if(tag.equals(blocks[i].tag) && blocks[i].isValid)
            {
                accessIndex++;
                return blocks[i];
            }
        }

        // if we reach here --> MISS
        return null;
    }

    // Get a Victim Block (OPT Replacement Policy)
    public Block getVictimBlock()
    {
        // start with the most recent block and access
        int farthestUsedBlock = accessIndex;
        int victimBlockIndex = -1;

        // iterate through all the blocks, find the one that will be access the furthest in the future
        for(int i = 0; i < blocks.length; i++)
        {
            int j;

            // iterate through all the accesses
            for(j = accessIndex + 1; j < accessList.size(); j++)
            {
                // if the tags are the same
                if(blocks[i].tag.equals(accessList.get(j)))
                {
                    // replace block if access is farther than farthestUsedBlock
                    if(j > farthestUsedBlock)
                    {
                        farthestUsedBlock = j;
                        victimBlockIndex = i;
                    }
                    break;
                }
            }

            // Case: Block is never used again --> return this block as victim
            if(j == accessList.size()) { return blocks[i]; }
        }

        // Case: if ALL blocks are never used again, return blocks[0]
        return victimBlockIndex == -1 ? blocks[0] : blocks[victimBlockIndex];
    }

    // Get an invalid block
    public Block getInvalidBlock()
    {
        // iterate through all blocks --> return first invalid block
        for(Block block : blocks) { if(!block.isValid) return block; }

        // if we reach here --> ALL blocks are valid
        return null;
    }

    // Return blocks list
    public Block[] getBlocks() { return blocks; }

    // Add a Write to the Access List
    public void addToAccessList(Boolean write, Long tag)
    {
        accessList.add(tag);
        accessListWrites.add(write);
    }
}


///////////////////////////////////////////////////////////////////////////////////////////////////////////////


/* FIFO Class:

    fifoIndex: current index to the irs t

 */

class FIFO extends Set
{
    int fifoIndex;

    // FIFO Class Creation
    public FIFO(int associativity, int blockSize)
    {
        this.associativity = associativity;
        this.blockSize = blockSize;

        // create array of blocks and fill it in
        blocks = new Block[associativity];
        for(int i = 0; i < blocks.length; i++) { blocks[i] = new Block(blockSize); }

        // FIFO Index begins at 0
        fifoIndex = 0;
    }

    // write a block, update its LRU count
    public void write(Block block, Long tag) { block.writeFIFO(tag, ++fifoIndex); }

    // read a block, update its LRU count
    public void read(Block block, Long tag) { block.readFIFO(tag, ++fifoIndex);}


    // check if a block is a hit/miss
    public Block isHIT(Long tag)
    {
        // run through entire block array and check each one
        for (int i = 0; i < blocks.length; i++)
        {
            // Case: HIT
            if(tag.equals(blocks[i].tag) && blocks[i].isValid) { return blocks[i]; }
        }

        // if we reach here, block not found --> MISS
        return null;
    }


    // Get the Victim Block to evict (LRU Replacement Policy)
    public Block getVictimBlock()
    {
        // start with the very first block and its fifo index
        Block victim = blocks[0];
        int highestFIFOIndex = blocks[0].fifoIndex;

        // iterate through each block, keeping track of the lowest LRU ranked block
        for(int i = 1; i < blocks.length; i++)
        {
            if(blocks[i].fifoIndex > highestFIFOIndex)
            {
                victim = blocks[i];
                highestFIFOIndex = victim.fifoIndex;
            }
        }

        // return the lowest ranked block
        return victim;
    }

    // Returns an invalid block
    public Block getInvalidBlock()
    {
        // iterate thorugh each block, return the first one that is invalid
        for(int i = 0; i < blocks.length; i++) { if(blocks[i].isValid == false) { return blocks[i]; } }

        // if we reach here --> NO INVALID BLOCKS
        return null;
    }

    // Just returns the array of blocks
    public Block[] getBlocks() {return blocks;}
}