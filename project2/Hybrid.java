import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import java.util.Arrays;

class Hybrid
{
    public Hybrid(int numChooserTablePCBits, int numGSharePCBits, int numGShareGlobalHistRegBits, int numBimodalPCBits, String traceFile)
    {
        // -------------- GENERAL PARAMETERS -------------- //

        // total number of predictions made // total number of INCORRECT predictions
        int numPredicts = 0, numIncorrect = 0;

        // threshold value for prediction --> Assignment says to set this to 4
        int thresholdVal = 4;

        // highest number for counter before saturating (can't go any higher) --> Assignment says branch counter extremes are 0/7
        int maxCounterVal = 7;

        // bit for actual branch outcome (1 = taken, 0 = not taken)
        long branchOutcomeHistoryBit = -1; // has to be initialize to something to prevent compliation error

        // values to be read in from the trace file in format <ADDRESS> <OUTCOME>, address has to be a LONG (to get index)
        long address;
        String outcome;

        // predictions of each of the 3 predictors (bimodal, gshare, hybrid)
        String bimodalPrediction, gsharePrediction, hybridPrediction;


        // -------------- CHOOSER TABLE PARAMETERS -------------- //

        // create and initialize chooserTable --> size is 2^n, where n = numChooserTablePCBits
        int[] chooserTable = new int[(int) Math.pow(2,numChooserTablePCBits)];
        Arrays.fill(chooserTable, 1);

        // bitmask for the lower n bits, where n = numChooserTablePCBits
        long chooserLowerNBitMask = (long) Math.pow(2,numChooserTablePCBits) - 1;


        // -------------- GSHARE PREDICTOR PARAMETERS -------------- //

        // n-bit global branch history register, where n = numGShareGlobalHistRegBits
        long gshareGlobalHist = 0;

        // bitmask for the lower n bits, where n = numPCBits
        long gshareLowerNBitMask = (long) Math.pow(2,numGSharePCBits) - 1;

        // bitmask for the reamining bits not covered by lowNBitMask (get remainng number of bits and shift all the way to the left)
        long gshareUpperNBitMask = ((long) Math.pow(2,numGSharePCBits - numGShareGlobalHistRegBits) - 1) << numGShareGlobalHistRegBits;

        // create GShare prediction table, starting value for each entry is threshold (like the smith predictor)
        int[] gsharePredictionTable = new int[(int) Math.pow(2,numGSharePCBits)];
        Arrays.fill(gsharePredictionTable, thresholdVal);


        // -------------- BIMODAL PREDICTOR PARAMETERS -------------- //

        // bitmask for the lower n bits, where n = numBimodalPCBits
        long bimodalLowerNBitMask = (long) Math.pow(2,numBimodalPCBits) - 1;

        // create Bimodal prediction table, starting value for each entry is threshold (like the smith predictor)
        int[] bimodalPredictionTable = new int[(int) Math.pow(2,numBimodalPCBits)];
        Arrays.fill(bimodalPredictionTable, thresholdVal);


        // -------------- READ TRACE FILE AND RUN PREDICTIONS -------------- //

        try (Scanner fileReader = new Scanner(new File(traceFile)))
        {
            // indices for the each of the predictors
            int bimodalIndex, gshareIndex, chooserIndex;

            // values for stroing correctness of each predictor (used for deciding which one to use/update)
            boolean bimodalCorrect,gshareCorrect;

            // read each line of the trace file
			while (fileReader.hasNext())
            {
                // read the address --> read the branch outcome
                address = Long.parseLong(fileReader.next(), 16);
                outcome = fileReader.next().toLowerCase().replaceAll("[^t,^n]", "");;

                // -------------- MAKING BIMODAL PREDICTION -------------- //

                // Assigment says get index by using low n PC Bits --> No XOR required b/c no global register bits
                bimodalIndex = (int) ((address >> 2) & bimodalLowerNBitMask);

                // Case: counter below threshold --> NOT TAKEN prediction
                if (bimodalPredictionTable[bimodalIndex] < thresholdVal) { bimodalPrediction = "n"; }

                // Case: counter above/equal threshold --> TAKEN prediction
                else { bimodalPrediction = "t"; }

                // -------------- MAKING GSHARE PREDICTION -------------- //

                // get the lower n bits (shifted 2 right to avoid outcome bits (MSB))
                long gshareLowerNBits = (address >> 2) & gshareLowerNBitMask;

                // Assigment says get index by using globalHistoy XOR lower n PC Bits
                gshareIndex = (int)((gshareLowerNBits ^ gshareGlobalHist));

                // Case: counter below threshold --> NOT TAKEN prediction
                if (gsharePredictionTable[gshareIndex] < thresholdVal) { gsharePrediction = "n"; }

                // Case: counter above/equal threshold --> TAKEN prediction
                else { gsharePrediction = "t"; }

                // -------------- HYBRID CHOOSER PREDICTION -------------- //

                // get the index for the chooser table (skip the 2 MSBs (history bits) )
                chooserIndex = (int)((address >> 2) & chooserLowerNBitMask);

                // Case: value in chooserTable under 2 --> BIMODAL Prediction Chosen
                if (chooserTable[chooserIndex] < 2)
                {
                    // we are using the bimodal prediction
                    hybridPrediction = bimodalPrediction;

                    // update bimodalPredictionTable[index] based on correctness (like Smith Counter)

                    // set counter to spefiic index of prediction table (allows for reuse of Smith Predictor Code here)
                    int counter = bimodalPredictionTable[bimodalIndex];

                    // actual outcome is taken --> +1 to counter, set counter to maxCounterVal if overflow
                    if(outcome.equals("t"))
                    {
                        // set MSB of Global history to 1
                        branchOutcomeHistoryBit = 1;

                        counter++;
                        if(counter > maxCounterVal) { counter = maxCounterVal; }
                    }

                    // actual outcome is not taken --> 11 to counter, set counter to 0 if underflow
                    if(outcome.equals("n"))
                    {
                        // set MSB of Global history to 0
                        branchOutcomeHistoryBit = 0;

                        counter--;
                        if(counter < 0) { counter = 0; }
                    }

                    // don't forget to update the actual value in the table
                    bimodalPredictionTable[bimodalIndex] = counter;
                }


                // Case: value in chooserTable over 2 --> GSHARE Prediction Chosen
                else
                {
                    // we are using the gshare prediction
                    hybridPrediction = gsharePrediction;

                    // update gsharePredictionTable[index] based on correctness (like Smith Counter)

                    // set counter to spefiic index of prediction table (allows for reuse of Smith Predictor Code here)
                    int counter = gsharePredictionTable[gshareIndex];

                    // actual outcome is taken --> +1 to counter, set counter to maxCounterVal if overflow
                    if(outcome.equals("t"))
                    {
                        // set MSB of Global history to 1
                        branchOutcomeHistoryBit = 1;

                        counter++;
                        if(counter > maxCounterVal) { counter = maxCounterVal; }
                    }

                    // actual outcome is not taken --> 11 to counter, set counter to 0 if underflow
                    if(outcome.equals("n"))
                    {
                        // set MSB of Global history to 0
                        branchOutcomeHistoryBit = 0;

                        counter--;
                        if(counter < 0) { counter = 0; }
                    }

                    // don't forget to update the actual value in the table
                    gsharePredictionTable[gshareIndex] = counter;
                }

                // update gshare globalBranchHistory
                gshareGlobalHist = (gshareGlobalHist >> 1) | (branchOutcomeHistoryBit << (numGShareGlobalHistRegBits - 1));

                // check if predict was actually correct
                if (hybridPrediction.compareTo(outcome) != 0) { numIncorrect++; }

                // check if either predictor was actually correct
                bimodalCorrect = bimodalPrediction.compareTo(outcome) == 0;
                gshareCorrect = gsharePrediction.compareTo(outcome) == 0;

                // update chooser based on correctness

                // Case: ONLY gshare is correct, +1 to chooser index, saturates at 3
                if (gshareCorrect && !bimodalCorrect)
                {
                    int counter = chooserTable[chooserIndex] + 1;
                    if(counter > 3) { counter = 3; }
                    chooserTable[chooserIndex] = counter;
                }

                // Case: ONLY bimodal is correct, +1 to chooser index, saturates at 0
                else if (bimodalCorrect && !gshareCorrect)
                {
                    int counter = chooserTable[chooserIndex] -1;
                    if(counter < 0) { counter = 0; }
                    chooserTable[chooserIndex] = counter;
                }

                // +1 to the total number of predicts
                numPredicts++;

                // DEBUG: LOG PREDICTION RESULTS
//                System.out.println("Prediction #" + (numPredicts+1));
//                System.out.println("address = " + address);
//                System.out.println("outcome = " + outcome);
//                System.out.println("gsharePrediction = " + gsharePrediction);
//                System.out.println("bimodalPrediction = " + bimodalPrediction);
//                System.out.println("hybridPrediction = " + hybridPrediction);
			}
		}
        catch (FileNotFoundException e)
        {
            System.out.println("Error: file not found");
            System.exit(-1);
        }

        // OUTPUT RESULTS OF SIMULATION
        System.out.println("COMMAND");
        System.out.println("./sim hybrid " + numChooserTablePCBits + " " + numGSharePCBits + " " + numGShareGlobalHistRegBits + " " + numBimodalPCBits + " " + traceFile);
        System.out.println("OUTPUT");
        System.out.println("number of predictions:\t\t" + numPredicts);
        System.out.println("number of mispredictions:\t" + numIncorrect);
        System.out.println("misprediction rate:\t\t" + String.format("%.2f", (Math.round((float)numIncorrect / numPredicts * 10000) / 100.0)) + "%");

        // OUTPUT RESULTS OF EACH PREDICTOR
        System.out.println("FINAL CHOOSER CONTENTS");
        for (int i = 0; i < chooserTable.length; i++) { System.out.println(i + "\t" + chooserTable[i]); }

        System.out.println("FINAL GSHARE CONTENTS");
        for (int i = 0; i < gsharePredictionTable.length; i++) { System.out.println(i + "\t" + gsharePredictionTable[i]); }

        System.out.println("FINAL BIMODAL CONTENTS");
        for (int i = 0; i < bimodalPredictionTable.length; i++) { System.out.println(i + "\t" + bimodalPredictionTable[i]); }

        // DEBUG: SEE SIMULATION RESULTS (terminal does save enough lines to see all of the output sometimes)
//        System.out.println("./sim hybrid " + numChooserTablePCBits + " " + numGSharePCBits + " " + numGShareGlobalHistRegBits + " " + numBimodalPCBits + " " + traceFile);
//        System.out.println("OUTPUT");
//        System.out.println("number of predictions:		" + numPredicts);
//        System.out.println("number of mispredimctions:	" + numIncorrect);
//        System.out.println("misprediction rate:		" + String.format("%.2f", (Math.round((float)numIncorrect / numPredicts * 10000) / 100.0)) + "%");
    }
}