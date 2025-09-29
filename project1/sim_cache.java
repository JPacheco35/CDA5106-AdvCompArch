import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

// Running Simulation Class
class sim_cache
{
	// Main Method
	public static void main(String[] args)
	{
		int blockSize, L1Size, L1Associativity, L2Size, L2Associativity, replacementPolicy, inclusionPolicy;

		// Read Terminal Arguments
		blockSize = Integer.parseInt(args[0]);
		L1Size = Integer.parseInt(args[1]);
		L1Associativity = args[2].equals("full") ? L1Size/blockSize : Integer.parseInt(args[2]);
		L2Size = Integer.parseInt(args[3]);
		L2Associativity = Integer.parseInt(args[4]);
		replacementPolicy = Integer.parseInt(args[5]);
		inclusionPolicy = Integer.parseInt(args[6]);
		Cache L2Cache = null;

		// Case: There is an L2 Cache --> create it
		if(L2Size > 0) { L2Cache = new Cache(L2Size, L2Associativity, blockSize, replacementPolicy, inclusionPolicy, null);}

		// Create L1Cache
		Cache L1Cache = new Cache(L1Size, L1Associativity, blockSize, replacementPolicy, inclusionPolicy, L2Cache);

		// Case: Inclusive Cache
		if(inclusionPolicy == 1) { L2Cache.parentCache = L1Cache; }

		// Read the traceFile
		try
		{
			File traceFile = new File(args[7]);
			Scanner scan = new Scanner(traceFile);

			// Case: OPT Replacement Policy --> preprocess addresses
			if(replacementPolicy == 2)
			{
				// read every single line in the file
				while(scan.hasNextLine())
				{
					// read inst + tokens
					String instruction = scan.nextLine();
					String[] tokens = instruction.split(" ");
	
					// convert to base 10
					Long dec = Long.decode("0x" + tokens[1]);

					// calculate tags, index, and write/read for L1Cache
					int index = (int) (dec / blockSize) % L1Cache.sets.length;
					Long tag = (dec / (L1Cache.sets.length * blockSize));
					Boolean write = tokens[0].equals("w");

					// insert it into the accessList for the appropriate set
					((OPT) L1Cache.sets[index]).addToAccessList(write, tag);
				}
			}

			// now read the rest of the file (like normal)
			scan = new Scanner(traceFile);
			while(scan.hasNextLine())
			{
				String instruction = scan.nextLine();
				String[] tokens = instruction.split(" ");

				// convert to base 10
				Long dec = Long.decode("0x" + tokens[1]);

				// Case: Write Instruction --> write to L1 Cache
				if(tokens[0].equals("w")) { L1Cache.write(dec); }

				// Case: Write Instruction --> read to L1 Cache
				else { L1Cache.read(dec); }
			}

			// Case: OPT Replacement Policy --> iterate through L2 AccessLists for L1 write backs
			if(replacementPolicy == 2 && L2Size > 0)
			{
				// iterate through each set
				for(Set set: L2Cache.sets)
				{
					// process each access on that set
					for(int i = 0; i < ((OPT) set).accessList.size(); i++)
					{
						// Case: Write
						if(((OPT) set).accessListWrites.get(i) == true) { L2Cache.write(((OPT) set).accessList.get(i)); }

						// Case: Read
						else { L2Cache.read(((OPT) set).accessList.get(i)); }
					}
				}
			}
			
			// OUTPUT RESULTS

			// Print Appropriate Policy Name
			String replacementPolicyString = "filler";
			if(replacementPolicy == 0) replacementPolicyString = "LRU";
			else if(replacementPolicy == 1) replacementPolicyString = "FIFO";
			else if(replacementPolicy == 2) replacementPolicyString = "Optimal";

			// OUTPUT SIMULATION PARAMETERS (Command Line Arguments)
			System.out.print("===== Simulator configuration =====\n");
			System.out.print("BLOCKSIZE:\t\t" + blockSize + "\n");
			System.out.print("L1_SIZE:\t\t" + L1Size + "\n");
			System.out.print("L1_ASSOC:\t\t" + L1Associativity + "\n");
			System.out.print("L2_SIZE:\t\t" + L2Size + "\n");
			System.out.print("L2_ASSOC:\t\t" + L2Associativity + "\n");
			System.out.print("REPLACEMENT POLICY:\t\t" + replacementPolicyString + "\n");
			System.out.print("INCLUSION PROPERTY:\t" + (inclusionPolicy == 1 ? "inclusive" : "non-inclusive") + "\n");

			// Format TraceFile so that we only have the filename (not the entire system path)
			System.out.print("trace_file:\t" + args[7].substring(args[7].lastIndexOf('\\') + 1) + "\n");

			// OUTPUT L1 CACHE STATE
			System.out.print("===== L1 contents =====\n");

			// iterate through each set --> print contents
			for(int i = 0; i < L1Cache.sets.length; i++)
			{
				System.out.print("Set\t" + i + ": ");
				for(int j = 0; j < L1Cache.sets[i].getBlocks().length; j++)
				{
					if(L1Cache.sets[i].getBlocks()[j].tag != null) { System.out.print(Long.toHexString(L1Cache.sets[i].getBlocks()[j].tag) + " " + (L1Cache.sets[i].getBlocks()[j].dirtyBit ? "D" : " ") + "\t"); }
					else { System.out.print("null\t"); }
				}
				System.out.print("\n");
			}

			// OUTPUT L2 CACHE STATE (if it exists)

			// iterate through each set --> print contents
			if(L2Size > 0)
			{
				System.out.print("===== L2 contents =====\n");
				for(int i = 0; i < L2Cache.sets.length; i++)
				{
					System.out.print("Set\t" + i + ": ");
					for(int j = 0; j < L2Cache.sets[i].getBlocks().length; j++)
					{
						if(L2Cache.sets[i].getBlocks()[j].tag != null) { System.out.print(Long.toHexString(L2Cache.sets[i].getBlocks()[j].tag) + " " + (L2Cache.sets[i].getBlocks()[j].dirtyBit ? "D" : " ") + "\t"); }
						else { System.out.print("null\t"); }
					}
					System.out.print("\n");
				}
			}

			// Use an empty dummy cache to prevent a crash here
			else { L2Cache = new Cache(1,1,1,0,0,null); }

			// OUTPUT MEMORY TRAFFIC
			int memtraffic;

			// Case: L2 Cache exists
			if(L2Size > 0) memtraffic = L2Cache.numReadMiss + L2Cache.numWriteMiss + L2Cache.numWriteBacks;

			// Case: L2 does NOT exist
			else memtraffic = L1Cache.numReadMiss + L1Cache.numWriteMiss + L1Cache.numWriteBacks;

			// Case: Inclusive Cache
			if(inclusionPolicy == 1){ memtraffic += L1Cache.numWriteBackToMainMem; }

			// prevent NaN crashes here
			String L1CacheMissRate = "0", L2CacheMissRate = "0";

			// Calculate L1 & L2 miss rates
			if(L1Cache.numReadMiss + L1Cache.numWriteMiss > 0 && L1Cache.numReads + L1Cache.numWrites > 0) { L1CacheMissRate = String.format("%.6f", (L1Cache.numReadMiss + L1Cache.numWriteMiss)/((double)L1Cache.numReads + (double) L1Cache.numWrites)); }
			if(L2Cache.numReadMiss > 0 && L2Cache.numReads > 0) { L2CacheMissRate = String.format("%.6f", L2Cache.numReadMiss /(double)L2Cache.numReads); }


			// OUTPUT SIMULATION RESULTS
			System.out.print("===== Simulation results (raw) =====\n");
			System.out.print("a. number of L1 reads:\t\t" + L1Cache.numReads + "\n");
			System.out.print("b. number of L1 read misses:\t" + L1Cache.numReadMiss + "\n");
			System.out.print("c. number of L1 writes: \t" + L1Cache.numWrites + "\n");
			System.out.print("d. number of L1 write misses:\t" + L1Cache.numWriteMiss + "\n");
			System.out.print("e. L1 miss rate:\t\t" + L1CacheMissRate + "\n");
			System.out.print("f. number of L1 writebacks:\t" + L1Cache.numWriteBacks + "\n");
			System.out.print("g. number of L2 reads:\t\t" + L2Cache.numReads + "\n");
			System.out.print("h. number of L2 read misses:\t" + L2Cache.numReadMiss + "\n");
			System.out.print("i. number of L2 writes:\t\t" + L2Cache.numWrites + "\n");
			System.out.print("j. number of L2 write misses:\t" + L2Cache.numWriteMiss + "\n");
			System.out.print("k. L2 miss rate:\t\t" +L2CacheMissRate + "\n");
			System.out.print("l. number of L2 writebacks:\t" + L2Cache.numWriteBacks + "\n");
			System.out.print("m. total memory traffic:\t" + memtraffic);
		}

		// Case: No File Found / Unreadable
		catch(FileNotFoundException e)
		{
			System.out.println("An error reading the file occured");
			e.printStackTrace();
		}
	}
}