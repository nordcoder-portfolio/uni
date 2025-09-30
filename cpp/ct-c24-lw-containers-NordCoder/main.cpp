#include "bucket_storage.hpp"
#include <iostream>


int main() {
	auto bs = BucketStorage<int>();
	for (int i = 0; i < 1000; i++)
		bs.insert(i);
	Iterator<int> it1 = bs.begin();
	Iterator<int> it2 = bs.begin();
	bs.erase(it1);
	

}