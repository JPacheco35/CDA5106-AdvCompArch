import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import java.util.Arrays;

class Bimodal
{
    public Bimodal(int numPCBits, String traceFile)
    {
        // total number of predictions made // total number of INCORRECT predictions
        int numPredicts = 0, numIncorrect = 0;

        // threshold value for prediction --> Assignment says to set this to 4
        int thresholdVal = 4;

        // highest number for counter before saturating (can't go any higher) --> Assignment says branch counter extremes are 0/7
        int maxCounterVal = 7;

        // create prediction table, starting value for each entry is threshold (like the smith predictor)
        int[] predictionTable = new int[(int) Math.pow(2,numPCBits)];
        Arrays.fill(predictionTable, thresholdVal);

        // bitmask for the lower n bits, where n = numPCBits
        long lowerNBitMask = (int) Math.pow(2,numPCBits) - 1;

        // values to be read in from the trace file in format <ADDRESS> <OUTCOME>, address has to be a LONG (to get index)
        String outcome;
        long address;

        // prediction made by the predictor
        String prediction;

        // read the trace file
        try (Scanner fileReader = new Scanner(new File(traceFile)))
        {
            // read every line in the trace file
            while (fileReader.hasNext())
            {
                // read the address --> read the branch outcome
                address = Long.parseLong(fileReader.next(), 16);
                outcome = fileReader.next();

                // get the lower n bits (shifted 2 right to avoid outcome bits (MSB))
                long lowerNbits = (address >> 2) & lowerNBitMask;

                // Assigment says get index by using low n PC Bits --> No XOR required b/c no global register bits
                int index = (int) lowerNbits;

                // Case: counter below threshold --> NOT TAKEN prediction
                if (predictionTable[index] < thresholdVal) { prediction = "n"; }

                // Case: counter above/equal threshold --> TAKEN prediction
                else { prediction = "t"; }

                // check if prediction was correct, +1 to numIncorrect if wrong
                if (prediction.compareTo(outcome) != 0) { numIncorrect++; }


                // update predictionTable[index] based on correctness (like Smith Counter)

                // set counter to spefiic index of prediction table (allows for reuse of Smith Predictor Code here)
                int counter = predictionTable[index];

                // actual outcome is taken --> +1 to counter, set counter to maxCounterVal if overflow
                if(outcome.equals("t"))
                {
                    counter++;
                    if(counter > maxCounterVal) { counter = maxCounterVal; }
                }

                // actual outcome is not taken --> 11 to counter, set counter to 0 if underflow
                if(outcome.equals("n"))
                {
                    counter--;
                    if(counter < 0) { counter = 0; }
                }

                // don't forget to update the actual value in the table
                predictionTable[index] = counter;

                // +1 to the total number of predicts
                numPredicts++;

                // DEBUG: LOG PREDICTION RESULTS
//                System.out.println("Prediction #" + (numPredicts+1));
//                System.out.println("address = " + address);
//                System.out.println("outcome = " + outcome);
//                System.out.println("prediction = " + prediction);
            }
        }
        catch (FileNotFoundException e)
        {
            System.out.println("Error: file not found");
            System.exit(-1);
        }

        // OUTPUT RESULTS OF SIMULATION
        System.out.println("COMMAND");
        System.out.println("./sim bimodal " + numPCBits + " " + traceFile);
        System.out.println("OUTPUT");
        System.out.println("number of predictions:\t\t" + numPredicts);
        System.out.println("number of mispredictions:\t" + numIncorrect);
        System.out.println("misprediction rate:\t\t" + String.format("%.2f", (Math.round((float)numIncorrect / numPredicts * 10000) / 100.0)) + "%");
        System.out.println("FINAL BIMODAL CONTENTS");
        for (int i = 0; i < predictionTable.length; i++) { System.out.println(i + "\t" + predictionTable[i]); }
        // DEBUG: SEE SIMULATION RESULTS (terminal does save enough lines to see all of the output sometimes)
//        System.out.println("number of predictions:		" + numPredicts);
//        System.out.println("number of mispredictions:	" + numIncorrect);
//        System.out.println("misprediction rate:		" + String.format("%.2f", (Math.round((float)numIncorrect / numPredicts * 10000) / 100.0)) + "%");
    }
}