//package uz.osonmarket;
//
//import java.util.Arrays;
//import java.util.Random;
//
//public class MainTest {
//
//    private static void print(int[] arr) {
//        System.out.println(Arrays.toString(arr));
//    }
//
//    // Asosiy chaqiruvchi metod (qulaylik uchun)
//    private static void mergeSort(int[] arr) {
//        if (arr == null || arr.length <= 1) {
//            return;
//        }
//        mergeSort(arr, 0, arr.length - 1);
//    }
//
//    // Rekursiv bo'lish metodi
//    private static void mergeSort(int[] arr, int left, int right) {
//        if (left >= right) {
//            return;
//        }
//
//        int mid = left + (right - left) / 2;
//        mergeSort(arr, left, mid);
//        mergeSort(arr, mid + 1, right);
//        merge(arr, left, mid, right);
//    }
//
//    // Birlashtirish metodi
//    private static void merge(int[] arr, int left, int mid, int right) {
//        int n1 = mid - left + 1;
//        int n2 = right - mid;
//
//        int[] leftArr = new int[n1];
//        int[] rightArr = new int[n2];
//
//        for (int i = 0; i < n1; i++) {
//            leftArr[i] = arr[left + i];
//        }
//        for (int j = 0; j < n2; j++) {
//            rightArr[j] = arr[mid + 1 + j];
//        }
//
//        int i = 0, j = 0, k = left;
//
//        while (i < n1 && j < n2) {
//            if (leftArr[i] <= rightArr[j]) {
//                arr[k++] = leftArr[i++];
//            } else {
//                arr[k++] = rightArr[j++];
//            }
//        }
//
//        while (i < n1) {
//            arr[k++] = leftArr[i++];
//        }
//
//        while (j < n2) {
//            arr[k++] = rightArr[j++];
//        }
//    }
//
//    private static void sort(int[] arr) {
//        mergeSort(arr);
//    }
//
//    public static void main(String[] args) {
//        Random random = new Random();
//
//        int n = random.nextInt() % 30 + 1;
//        int[] arr = new int[n];
//        for (int i = 0; i < n; i++) {
//            do arr[i] = random.nextInt() % 100;
//            while (arr[i] < 0);
//
//        }
//
//        print(arr);
//        sort(arr);
//        print(arr);
//    }
//}